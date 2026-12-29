package com.pasti_bisa.backend.modules.content.application;

import java.io.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.*;
import com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.*;
import com.pasti_bisa.backend.modules.operations.application.JobQueue;
import com.pasti_bisa.backend.shared.web.*;

@Service
public class WorkbookImportService {
    private final WorkbookRepository repository;private final ContentRepository content;private final WorkbookParser parser;
    private final WorkbookTemplateRepository templates;private final QuestionImageRepository images;
    private final ImportFileStorage storage;private final JobQueue jobs;private final TransactionTemplate transactions;private final QuestionPublishingMetrics metrics;
    private final WorkbookV3Format v3;
    public WorkbookImportService(WorkbookRepository repository,ContentRepository content,WorkbookParser parser,ImportFileStorage storage,JobQueue jobs,PlatformTransactionManager manager,WorkbookTemplateRepository templates,QuestionImageRepository images,QuestionPublishingMetrics metrics,WorkbookV3Format v3){
        this.v3=v3;
        this.templates=templates;this.images=images;this.repository=repository;this.content=content;this.parser=parser;this.storage=storage;this.jobs=jobs;this.metrics=metrics;transactions=new TransactionTemplate(manager);
    }
    @Transactional(readOnly=true) public PageResponse<QuestionSource> sources(SourceQuery q){return repository.sources(q);}
    @Transactional(readOnly=true) public QuestionSource source(UUID id){return repository.source(id);}
    @Transactional public QuestionSource createSource(String email,SourceRequest b){return repository.createSource(content.actor(email),b);}
    @Transactional public QuestionSource sourceStatus(String email,UUID id,SourceStatus b){return repository.status(content.actor(email),id,b);}
    @Transactional public QuestionSource link(String email,UUID id,LinkSourceQuestion b){return repository.link(content.actor(email),id,b);}
    @Transactional(readOnly=true) public PageResponse<SourceItem> sourceItems(UUID id,int offset,int limit){return repository.sourceItems(id,offset,limit);}
    @Transactional(readOnly=true) public byte[] template(UUID id)throws IOException{return parser.template(repository.templateSheets(id));}
    @Transactional(readOnly=true) public List<SheetMapping> templateMapping(UUID id){return repository.templateSheets(id).stream().map(s->new SheetMapping(s.name(),s.subtestId())).toList();}
    @Transactional(readOnly=true) public PageResponse<WorkbookImport> imports(WorkbookQuery q){return repository.imports(q);}
    public WorkbookImport upload(String email,InputStream input,String name,WorkbookMetadata metadata)throws IOException{
        var file=storage.storeWorkbook(input,name);boolean[] reused={false};UUID id;
        try{
            validateTemplateMetadata(file,metadata);
            id=transactions.execute(status->{
            UUID actor=content.actor(email);
            if(metadata.templateVersionId()==null)metrics.record("legacy_template_upload",java.util.Map.of("mode","MANUAL_MAPPING"));
            var resolved=templates.resolve(actor,metadata);
            String canonicalMapping=resolved.sheets().stream().sorted(Comparator.comparing(SheetMapping::sheetName)).map(m->m.sheetName().length()+":"+m.sheetName()+":"+m.subtestId()).collect(java.util.stream.Collectors.joining("|"));
            String mappingHash=com.pasti_bisa.backend.modules.exam.application.ExamService.hash((metadata.templateVersionId()==null?"":metadata.templateVersionId()+"|")+canonicalMapping);
            var duplicate=repository.duplicate(actor,file.sha256(),resolved.questionSetId(),mappingHash);
            if(duplicate.isEmpty()&&metadata.templateVersionId()==null)duplicate=repository.duplicate(actor,file.sha256(),resolved.questionSetId(),com.pasti_bisa.backend.modules.exam.application.ExamService.hash("null|"+canonicalMapping));
            if(duplicate.isPresent()){reused[0]=true;return duplicate.get();}
            UUID batch=repository.createImport(actor,file,resolved,mappingHash);templates.pin(batch,metadata.templateVersionId());return batch;
        });}catch(IOException|RuntimeException e){try{storage.deleteUncommitted(file);}catch(IOException cleanup){e.addSuppressed(cleanup);}throw e;}
        if(reused[0])storage.deleteUncommitted(file);return repository.get(id);
    }
    private void validateTemplateMetadata(com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.StoredUpload file,WorkbookMetadata metadata)throws IOException{
        if(metadata.templateVersionId()==null)return;
        var version=templates.get(metadata.templateVersionId());if(version.schemaVersion()==WorkbookV3Format.SCHEMA_VERSION){validateV3Package(file,version.id(),metadata);return;}if(version.schemaVersion()!=2)return;
        Map<String,String> values;
        try(var materialized=storage.materialize(new StoredFileLocation(file.provider(),file.path()))) {
            values=parser.templateMetadata(materialized.path());
        }
        if(values.isEmpty()){metrics.record("legacy_template_upload",java.util.Map.of("examTypeId",version.examTypeId().toString(),"mode","V2_WITHOUT_META"));return;}
        var definition=templates.definitionV2(version.id());
        if(!"2".equals(values.get("schema_version"))||!version.id().toString().equals(values.get("template_version_id"))
                ||!definition.categoryCode().equals(values.get("category_code"))||!definition.examTypeCode().equals(values.get("exam_type_code")))
            throw new BusinessException(400,"TEMPLATE_METADATA_MISMATCH","Workbook template identity does not match the selected template version");
        boolean scoped=values.containsKey("source_year")||values.containsKey("source_title")||values.containsKey("usage_scope");
        if(!scoped){metrics.record("legacy_template_upload",java.util.Map.of("examTypeId",version.examTypeId().toString(),"mode","V2_UNSCOPED"));return;}
        String year=metadata.sourceYear()==null?null:metadata.sourceYear().toString(),title=metadata.sourceTitle()==null?null:metadata.sourceTitle().trim();
        if(values.getOrDefault("source_year","").isBlank()||values.getOrDefault("source_title","").isBlank()||values.getOrDefault("usage_scope","").isBlank())
            throw new BusinessException(400,"TEMPLATE_SCOPE_REQUIRED","Fill source year, source title and usage scope in _META before upload");
        if(!Objects.equals(values.get("source_year"),year)||!Objects.equals(values.get("source_title"),title)||!Objects.equals(values.get("usage_scope"),metadata.usageScope()))
            throw new BusinessException(400,"TEMPLATE_SCOPE_MISMATCH","Workbook _META scope must match upload metadata");
    }
    private void validateV3Package(StoredUpload file, UUID version, WorkbookMetadata metadata) throws IOException {
        WorkbookV3Format.PackageInfo info;
        try (var materialized = storage.materialize(new StoredFileLocation(file.provider(), file.path()))) {
            info = v3.packageInfo(materialized.path());
        }
        String examType = WorkbookV3Format.examTypeLabel(templates.definitionV2(version));
        if (!info.examType().equalsIgnoreCase(examType) || !info.version().toUpperCase(Locale.ROOT).startsWith("V3")) {
            throw new BusinessException(400, "TEMPLATE_METADATA_MISMATCH", "File ini bukan template V3 untuk " + examType + ". Unduh template terbaru.");
        }
        if (info.title().isBlank() || info.year().isBlank() || info.usageScope().isBlank()) {
            throw new BusinessException(400, "TEMPLATE_SCOPE_REQUIRED", "Isi Nama Paket, Tahun, dan Dipakai Untuk di sheet INFO_PAKET.");
        }
        var different = new ArrayList<String>();
        if (metadata.sourceTitle() == null || !info.title().equals(metadata.sourceTitle().trim())) {
            different.add("Nama Paket");
        }
        if (!info.year().equals(String.valueOf(metadata.sourceYear()))) {
            different.add("Tahun");
        }
        if (!info.usageScope().equals(metadata.usageScope())) {
            different.add("Dipakai Untuk");
        }
        if (!different.isEmpty()) {
            throw new BusinessException(400, "TEMPLATE_SCOPE_MISMATCH", String.join(", ", different)
                    + " di sheet INFO_PAKET berbeda dengan yang dipilih saat mengunggah.");
        }
    }
    private List<ParsedSheet> parse(java.nio.file.Path path, WorkbookWork work, UUID pinned) throws IOException {
        if (pinned != null && templates.get(pinned).schemaVersion() == WorkbookV3Format.SCHEMA_VERSION) {
            return v3.parse(path, templates.definitionV2(pinned));
        }
        return parser.parse(path, work.mappings(), pinned != null);
    }
    public void process(JobQueue.Job job)throws IOException{
        UUID id=UUID.fromString(job.payload().get("batchId").asString());var work=repository.work(id);
        var staged=new ArrayList<com.pasti_bisa.backend.modules.content.application.dto.ContentDtos.StoredUpload>();
        try{UUID pinned=templates.pinnedVersion(id);List<ParsedSheet> parsed;
            try(var materialized=storage.materialize(new StoredFileLocation(work.provider(),work.path()))) {
                parsed=parse(materialized.path(),work,pinned);
            }
            if(pinned!=null){
                var version=templates.get(pinned);
                metrics.record("workbook_template_upload",java.util.Map.of("schemaVersion",String.valueOf(version.schemaVersion()),"examTypeId",version.examTypeId().toString()));
                if(version.schemaVersion()==1)metrics.record("legacy_template_upload",java.util.Map.of("examTypeId",version.examTypeId().toString(),"mode","PINNED_V1"));
                if(version.schemaVersion()>=2)parsed=parsed.stream().map(sheet->new ParsedSheet(sheet.name(),sheet.index(),sheet.rows().stream().map(row->{
                    UUID topic=row.topicId();
                    if(topic==null&&row.topicCode()!=null&&!row.topicCode().isBlank())topic=templates.resolveTopicCode(pinned,work.mappings().stream().filter(m->m.sheetName().equals(sheet.name())).findFirst().orElseThrow().subtestId(),row.topicCode());
                    return new ParsedRow(row.row(),row.code(),topic,row.topicCode(),row.difficulty(),row.content(),row.errors(),row.images());
                }).toList())).toList();
            }
            var finalParsed=parsed;
            for(var sheet:finalParsed)for(var row:sheet.rows())for(var image:row.images())staged.add(storage.storeImage(image.id(),image.bytes(),image.mime()));
            transactions.executeWithoutResult(status->{jobs.requireLease(job);
                for(var sheet:finalParsed)for(var row:sheet.rows())for(var image:row.images()){
                    var file=staged.stream().filter(f->f.id().equals(image.id())).findFirst().orElseThrow();images.register(id,file,image.mime());
                }
                repository.extracted(work,finalParsed);
            });
        }catch(IOException|RuntimeException e){
            for(var file:staged)try{storage.deleteUncommitted(file);}catch(IOException cleanup){e.addSuppressed(cleanup);}
            String code=e instanceof BusinessException b?b.code():"WORKBOOK_EXTRACTION_FAILED";
            String detail=e instanceof BusinessException?e.getMessage():null;
            transactions.executeWithoutResult(status->{jobs.requireLease(job);repository.failed(id,code,detail);});throw e;
        }
    }
    @Transactional(readOnly=true) public WorkbookImport get(UUID id){return repository.get(id);}
    @Transactional(readOnly=true) public PageResponse<ExcelCandidate> candidates(UUID id,UUID sheet,int offset,int limit){return repository.candidates(id,sheet,offset,limit);}
    @Transactional public ExcelCandidate correct(String email,UUID batch,UUID candidate,CandidateCorrection b){return repository.correct(content.actor(email),batch,candidate,b);}
    @Transactional public List<QuestionResponse> save(String email,UUID batch,SaveWorkbookCandidates b){return repository.save(content.actor(email),batch,b);}
    public KeyRefreshReport refreshAnswerKeys(String email,UUID batch,String reason)throws IOException{
        var info=repository.get(batch);
        if(!List.of("READY","NEEDS_INPUT").contains(info.status()))throw new BusinessException(409,"IMPORT_NOT_REVIEWABLE","Wait for extraction to finish");
        var work=repository.work(batch);
        List<ParsedSheet> parsed;
        try(var materialized=storage.materialize(new StoredFileLocation(work.provider(),work.path()))) {
            parsed=parse(materialized.path(),work,templates.pinnedVersion(batch));
        }
        return transactions.execute(status->repository.refreshAnswerKeys(content.actor(email),batch,parsed,reason));
    }
}
