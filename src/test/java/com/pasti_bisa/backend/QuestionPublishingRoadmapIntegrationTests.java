package com.pasti_bisa.backend;

import com.pasti_bisa.backend.modules.content.adapter.out.demo.DemoDataSeeder;
import com.pasti_bisa.backend.modules.content.application.WorkbookColumns;
import com.pasti_bisa.backend.modules.content.application.WorkbookImportService;
import com.pasti_bisa.backend.modules.content.application.WorkbookTemplateService;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.WorkbookMetadata;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookTemplateDtos.TemplateScope;
import com.pasti_bisa.backend.modules.content.domain.ContentModels;
import com.pasti_bisa.backend.modules.content.domain.QuestionValidator;
import com.pasti_bisa.backend.modules.exam.application.ExamFormSetService;
import com.pasti_bisa.backend.modules.exam.application.ExamRepository;
import com.pasti_bisa.backend.modules.exam.application.ExamService;
import com.pasti_bisa.backend.modules.exam.application.InitialAssessmentService;
import com.pasti_bisa.backend.modules.exam.application.LeaderboardEventService;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamDtos.AnswerRequest;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamFormSetDtos.GenerateFormSetRequest;
import com.pasti_bisa.backend.modules.exam.application.dto.InitialAssessmentDtos.AssessmentAdminRequest;
import com.pasti_bisa.backend.modules.exam.application.dto.InitialAssessmentDtos.AssessmentPublishRequest;
import com.pasti_bisa.backend.modules.exam.application.dto.LeaderboardEventDtos.CreateEventRequest;
import com.pasti_bisa.backend.modules.exam.application.dto.LeaderboardEventDtos.CreateWeeklyChallengeRequest;
import com.pasti_bisa.backend.modules.operations.application.JobQueue;
import com.pasti_bisa.backend.shared.web.BusinessException;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ActiveProfiles("demo")
@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class QuestionPublishingRoadmapIntegrationTests {
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    @Autowired ExamFormSetService formSets;
    @Autowired LeaderboardEventService leaderboards;
    @Autowired InitialAssessmentService assessments;
    @Autowired WorkbookTemplateService templates;
    @Autowired WorkbookImportService workbooks;
    @Autowired JobQueue jobs;
    @Autowired ExamRepository exams;
    @Autowired ExamService examService;

    String staffEmail;
    String adminEmail;

    @BeforeAll
    void actors() {
        staffEmail=createActor("QUESTION_STAFF");
        adminEmail=createActor("PLATFORM_ADMIN");
    }

    @Test
    void generatedFormsAreImmutableBalancedAndCompetitiveAssignmentsAreStable() {
        UUID blueprint=DemoDataSeeder.id("UTBK:blueprint");
        UUID version=DemoDataSeeder.id("UTBK:blueprint-version");
        var set=formSets.generate(staffEmail,blueprint,version,
                new GenerateFormSetRequest("BALANCED_VARIANTS",2,"weekly-"+UUID.randomUUID(),"Roadmap verification"));
        assertThat(set.forms()).hasSize(2);
        assertThat(set.forms()).allMatch(form->form.status().equals("PUBLISHED")&&form.items().size()==3);
        assertThat(set.forms().stream().map(form->form.items().stream().map(item->item.questionVersionId()).toList()).distinct()).hasSize(2);
        assertThat(set.forms()).allMatch(form->form.compositionSignature().equals(set.compositionSignature()));

        Instant now=Instant.now();
        var weekly=leaderboards.createWeekly(adminEmail,new CreateWeeklyChallengeRequest("WEEKLY_"+compact(),"Weekly balanced challenge",set.id(),
                now.minusSeconds(60),now.plusSeconds(3600),now.minusSeconds(30),now.plusSeconds(7200),now.plusSeconds(10800)),"roadmap-test");
        leaderboards.open(adminEmail,weekly.cohortId(),"roadmap-test");
        String first=createActor("CUSTOMER"),second=createActor("CUSTOMER");
        leaderboards.register(first,weekly.cohortId());leaderboards.register(second,weekly.cohortId());
        var firstAttempt=leaderboards.start(first,weekly.cohortId(),"weekly-first-"+compact());
        var replay=leaderboards.start(first,weekly.cohortId(),"weekly-replay-"+compact());
        var secondAttempt=leaderboards.start(second,weekly.cohortId(),"weekly-second-"+compact());
        assertThat(replay.attemptId()).isEqualTo(firstAttempt.attemptId());
        assertThat(replay.formId()).isEqualTo(firstAttempt.formId());
        assertThat(List.of(firstAttempt.formId(),secondAttempt.formId())).allSatisfy(form->assertThat(jdbc.queryForObject(
                "SELECT form_set_id FROM exam_form WHERE id=?",UUID.class,form)).isEqualTo(set.id()));

        var fixed=formSets.generate(staffEmail,blueprint,version,
                new GenerateFormSetRequest("FIXED_FORM",1,"official-"+UUID.randomUUID(),"Official form verification"));
        UUID form=fixed.forms().getFirst().id();
        var official=leaderboards.create(adminEmail,new CreateEventRequest("OFFICIAL_"+compact(),"Official leaderboard",form,DemoDataSeeder.id("policy"),
                now.minusSeconds(60),now.plusSeconds(3600),now.minusSeconds(30),now.plusSeconds(7200),now.plusSeconds(10800)),"roadmap-test");
        leaderboards.open(adminEmail,official.cohortId(),"roadmap-test");
        String officialOne=createActor("CUSTOMER"),officialTwo=createActor("CUSTOMER");
        leaderboards.register(officialOne,official.cohortId());leaderboards.register(officialTwo,official.cohortId());
        var officialAttemptOne=leaderboards.start(officialOne,official.cohortId(),"official-one-"+compact());
        var officialAttemptTwo=leaderboards.start(officialTwo,official.cohortId(),"official-two-"+compact());
        assertThat(officialAttemptOne.formId()).isEqualTo(form);assertThat(officialAttemptTwo.formId()).isEqualTo(form);
        var firstOrder=jdbc.queryForList("SELECT question_version_id::text||':'||option_order::text FROM attempt_item WHERE attempt_id=? ORDER BY position",String.class,officialAttemptOne.attemptId());
        var secondOrder=jdbc.queryForList("SELECT question_version_id::text||':'||option_order::text FROM attempt_item WHERE attempt_id=? ORDER BY position",String.class,officialAttemptTwo.attemptId());
        assertThat(secondOrder).isEqualTo(firstOrder);
    }

    @Test
    void initialAssessmentsAreIndependentPerExamType() {
        var utbk=createAssessment("UTBK");
        var cpns=createAssessment("CPNS");
        assessments.publish(staffEmail,utbk.id(),new AssessmentPublishRequest(utbk.revision(),"Activate UTBK assessment"),"assessment-utbk");
        assessments.publish(staffEmail,cpns.id(),new AssessmentPublishRequest(cpns.revision(),"Activate CPNS assessment"),"assessment-cpns");
        assertThat(assessments.version(utbk.id()).status()).isEqualTo("ACTIVE");
        assertThat(assessments.version(cpns.id()).status()).isEqualTo("ACTIVE");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM initial_assessment_version WHERE status='ACTIVE'",Integer.class)).isGreaterThanOrEqualTo(2);
        assertThat(assessments.version(utbk.id()).trackId()).isNotEqualTo(assessments.version(cpns.id()).trackId());
        String customer=createActor("CUSTOMER");
        var utbkAttempt=examService.startAssessment(customer,"utbk-assessment-"+compact(),utbk.examTypeId());
        examService.finalizeAssessment(customer,utbkAttempt.attemptId());examService.score(utbkAttempt.attemptId());
        var cpnsAttempt=examService.startAssessment(customer,"cpns-assessment-"+compact(),cpns.examTypeId());
        examService.finalizeAssessment(customer,cpnsAttempt.attemptId());examService.score(cpnsAttempt.attemptId());
        assertThat(assessments.status(customer,utbk.examTypeId()).status()).isEqualTo("COMPLETED");
        assertThat(assessments.status(customer,cpns.examTypeId()).status()).isEqualTo("COMPLETED");
    }

    @Test
    void templateV2ContainsSystemSheetsAndStableTopicCodes() throws Exception {
        for(String product:List.of("UTBK","CPNS","KEDINASAN","SEKOLAH"))
            assertThat(templates.available(DemoDataSeeder.id(product+":type"))).anyMatch(item->item.schemaVersion()==2);
        UUID examType=DemoDataSeeder.id("KEDINASAN:type");String sourceTitle="Kedinasan scoped template "+compact();
        var available=templates.available(examType);
        var version=available.stream().filter(item->item.schemaVersion()==2).findFirst().orElseThrow();
        byte[] bytes=templates.download(version.id(),new TemplateScope(2027,sourceTitle,"TRYOUT"));byte[] uploadBytes;
        try(var workbook=new XSSFWorkbook(new ByteArrayInputStream(bytes));var output=new ByteArrayOutputStream()){
            assertThat(workbook.getSheet("_README")).isNotNull();
            assertThat(workbook.getSheet("_META")).isNotNull();
            assertThat(workbook.getSheet("_TOPICS")).isNotNull();
            assertThat(workbook.getSheet("_STIMULI")).isNotNull();
            var meta=new java.util.HashMap<String,String>();for(var row:workbook.getSheet("_META"))meta.put(row.getCell(0).getStringCellValue(),row.getCell(1).toString());
            assertThat(meta).containsEntry("source_year","2027").containsEntry("source_title",sourceTitle).containsEntry("usage_scope","TRYOUT");
            var content=workbook.getSheet(version.sheets().getFirst().sheetName());
            assertThat(content.getRow(0).getCell(1).getStringCellValue()).isEqualTo("topic_code");
            assertThat(content.getRow(0).getCell(2).getStringCellValue()).isEqualTo("question_type");
            String topicCode=workbook.getSheet("_TOPICS").getRow(1).getCell(0).getStringCellValue();var row=content.createRow(1);
            var values=Map.of("question_code","MATRIX_ALL_FALSE","topic_code",topicCode,"question_type","TRUE_FALSE_MATRIX",
                "question_text","Evaluate both statements","option_a","Statement A","option_b","Statement B",
                "answer_payload","A=FALSE;B=FALSE","explanation","Both statements are false","difficulty","MEDIUM","shuffle_allowed","false");
            for(int index=0;index<WorkbookColumns.V2_HEADERS.size();index++)row.createCell(index).setCellValue(values.getOrDefault(WorkbookColumns.V2_HEADERS.get(index),""));
            workbook.write(output);uploadBytes=output.toByteArray();
        }
        assertThatThrownBy(()->workbooks.upload(staffEmail,new ByteArrayInputStream(uploadBytes),"kedinasan-wrong-scope.xlsx",
            new WorkbookMetadata(null,null,examType,2027,sourceTitle+" changed","TRYOUT",version.id())))
            .isInstanceOfSatisfying(BusinessException.class,error->assertThat(error.code()).isEqualTo("TEMPLATE_SCOPE_MISMATCH"));
        var uploaded=workbooks.upload(staffEmail,new ByteArrayInputStream(uploadBytes),"kedinasan-scoped-v2.xlsx",
            new WorkbookMetadata(null,null,examType,2027,sourceTitle,"TRYOUT",version.id()));
        var job=jobs.claim().orElseThrow();assertThat(job.payload().get("batchId").asString()).isEqualTo(uploaded.id().toString());
        workbooks.process(job);jobs.succeeded(job);assertThat(workbooks.get(uploaded.id()).status()).isEqualTo("READY");
        assertThat(workbooks.get(uploaded.id()).validCount()).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT code FROM topic WHERE id=?",String.class,DemoDataSeeder.id("KEDINASAN:topic"))).startsWith("TOPIC_");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM question_publishing_metric WHERE metric_name='workbook_template_download'",Integer.class)).isPositive();
    }

    @Test
    void numericAndMatrixResponsesUseTypedPayloadsAndScoreDeterministically() {
        UUID user=createUser("CUSTOMER");
        UUID blueprintVersion=DemoDataSeeder.id("SEKOLAH:blueprint-version");
        UUID section=DemoDataSeeder.id("SEKOLAH:section");
        UUID subtest=DemoDataSeeder.id("SEKOLAH:subtest");
        UUID attempt=UUID.randomUUID();
        jdbc.update("INSERT INTO attempt(id,user_id,blueprint_version_id,mode,status,idempotency_key,started_at,deadline_at) VALUES(?,?,?,'PRACTICE','IN_PROGRESS',?,now(),now()+interval '1 hour')",
                attempt,user,blueprintVersion,"typed-"+compact());
        UUID numericQuestion=UUID.randomUUID(),numericVersion=UUID.randomUUID();
        jdbc.update("INSERT INTO question(id,subtest_id,code) VALUES(?,?,?)",numericQuestion,subtest,"NUMERIC-"+compact());
        jdbc.update("INSERT INTO question_version(id,question_id,version,stem,explanation,status,answer_type,answer_key) VALUES(?,?,1,'{\"text\":\"2.5 + 2.5\"}','Five','PUBLISHED','NUMERIC_SHORT_ANSWER','{\"value\":5,\"tolerance\":0.01}')",numericVersion,numericQuestion);
        jdbc.update("INSERT INTO attempt_item(id,attempt_id,question_id,question_version_id,section_id,position,option_order) VALUES(gen_random_uuid(),?,?,?,?,1,'[]')",
                attempt,numericQuestion,numericVersion,section);
        var response=json.createObjectNode().put("value",5.005);
        var saved=exams.saveAnswer(attempt,1,new AnswerRequest(null,false,0,null,response),Instant.now());
        assertThat(saved.response().get("value").decimalValue()).isEqualByComparingTo("5.005");
        var scoring=exams.scoringItems(attempt).getFirst();
        assertThat(scoring.answered()).isTrue();
        assertThat(scoring.correct()).isTrue();

        UUID matrixQuestion=UUID.randomUUID(),matrixVersion=UUID.randomUUID();
        jdbc.update("INSERT INTO question(id,subtest_id,code) VALUES(?,?,?)",matrixQuestion,subtest,"MATRIX-"+compact());
        jdbc.update("INSERT INTO question_version(id,question_id,version,stem,explanation,status,answer_type,answer_key) VALUES(?,?,1,'{\"text\":\"Evaluate the statements\"}','Matrix explanation','DRAFT','TRUE_FALSE_MATRIX','{\"A\":false,\"B\":false}')",matrixVersion,matrixQuestion);
        jdbc.update("INSERT INTO question_option(id,question_version_id,option_code,content,original_position,correct_key,score_weight) VALUES(gen_random_uuid(),?,'A','{\"text\":\"Statement A\"}',1,false,0),(gen_random_uuid(),?,'B','{\"text\":\"Statement B\"}',2,false,0)",matrixVersion,matrixVersion);
        jdbc.update("UPDATE question_version SET status='PUBLISHED' WHERE id=?",matrixVersion);
        jdbc.update("INSERT INTO attempt_item(id,attempt_id,question_id,question_version_id,section_id,position,option_order) VALUES(gen_random_uuid(),?,?,?,?,2,'[\"A\",\"B\"]')",
                attempt,matrixQuestion,matrixVersion,section);
        var matrix=json.createObjectNode().put("A",false).put("B",false);
        var matrixDomain=new ContentModels.Question("Matrix",List.of(new ContentModels.Option("A","Statement A",false,BigDecimal.ZERO),new ContentModels.Option("B","Statement B",false,BigDecimal.ZERO)),"Explanation",false,List.of(),"TRUE_FALSE_MATRIX",matrix);
        assertThat(QuestionValidator.publicationErrors(matrixDomain)).isEmpty();
        exams.saveAnswer(attempt,2,new AnswerRequest(null,false,0,null,matrix),Instant.now());
        assertThat(exams.scoringItems(attempt).get(1).correct()).isTrue();
        jdbc.update("UPDATE answer SET response_payload='{\"A\":false}'::jsonb,revision=revision+1 WHERE attempt_item_id=(SELECT id FROM attempt_item WHERE attempt_id=? AND position=2)",attempt);
        assertThat(jdbc.queryForObject("SELECT answer_matches_key(id) FROM attempt_item WHERE attempt_id=? AND position=2",Boolean.class,attempt)).isFalse();
    }

    private com.pasti_bisa.backend.modules.exam.application.dto.InitialAssessmentDtos.AssessmentVersion createAssessment(String category){
        UUID type=DemoDataSeeder.id(category+":type");
        var versions=jdbc.query("""
                SELECT v.id FROM question_version v JOIN question q ON q.id=v.question_id
                JOIN subtest s ON s.id=q.subtest_id WHERE s.exam_type_id=? AND v.status='PUBLISHED'
                ORDER BY q.code LIMIT 12
                """,(r,n)->r.getObject(1,UUID.class),type);
        return assessments.create(staffEmail,new AssessmentAdminRequest(type,category+" initial assessment",600,DemoDataSeeder.id("policy"),versions,"Create track-scoped assessment"),"create-"+category);
    }

    private String createActor(String role){UUID id=createUser(role);return jdbc.queryForObject("SELECT email_canonical FROM app_user WHERE id=?",String.class,id);}
    private UUID createUser(String role){
        UUID id=UUID.randomUUID();String email=role.toLowerCase()+"-"+compact()+"@example.com";
        jdbc.update("INSERT INTO app_user(id,email,email_canonical,password_hash,display_name,status) VALUES(?,?,?,?,?,'ACTIVE')",id,email,email,"test-only-hash",role+" roadmap test");
        jdbc.update("INSERT INTO user_role(user_id,role_code) VALUES(?,?)",id,role);return id;
    }
    private static String compact(){return UUID.randomUUID().toString().replace("-","").substring(0,16).toUpperCase();}
}

