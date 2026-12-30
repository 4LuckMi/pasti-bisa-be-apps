package com.pasti_bisa.backend.modules.exam.application;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import com.pasti_bisa.backend.modules.exam.application.SessionBlueprintRepository.SessionBlueprint;
import com.pasti_bisa.backend.modules.exam.application.SessionBlueprintRepository.SessionSection;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamDtos.Blueprint;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamDtos.SessionResponse;
import com.pasti_bisa.backend.modules.exam.application.dto.ExamDtos.StartPracticeRequest;
import com.pasti_bisa.backend.modules.exam.application.dto.PracticeCategoryDtos.LatestScore;
import com.pasti_bisa.backend.modules.exam.application.dto.PracticeCategoryDtos.PracticeCategoriesResponse;
import com.pasti_bisa.backend.modules.exam.application.dto.PracticeCategoryDtos.PracticeCategory;
import com.pasti_bisa.backend.modules.exam.application.dto.PracticeCategoryDtos.PracticeStock;
import com.pasti_bisa.backend.modules.exam.application.dto.PracticeCategoryDtos.PracticeSubtest;
import com.pasti_bisa.backend.shared.web.BusinessException;

/** Latihan campuran per kategori ujian. TKA dikerjakan per mapel. */
@Service
public class PracticeCategoryService {
    private static final int SECONDS_PER_QUESTION = 120;
    private static final int MAX_TITLE = 180;
    private static final String SUBJECT_CATEGORY = "SEKOLAH";
    private final PracticeCategoryRepository practice;
    private final SessionBlueprintRepository blueprints;
    private final ExamService exams;

    public PracticeCategoryService(PracticeCategoryRepository practice, SessionBlueprintRepository blueprints, ExamService exams) {
        this.practice = practice;
        this.blueprints = blueprints;
        this.exams = exams;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PracticeCategoriesResponse categories(String email) {
        var stock = practice.stock().stream().collect(Collectors.groupingBy(PracticeStock::category));
        var scores = practice.latestScores(email);
        return new PracticeCategoriesResponse(practice.activeCategories().stream()
                .map(category -> category(category, stock.getOrDefault(category, List.of()), scores.get(category)))
                .toList());
    }

    private static PracticeCategory category(String category, List<PracticeStock> stock, LatestScore latest) {
        var sections = bySubject(category) ? stock : mainExam(stock);
        var subtests = sections.stream().map(section -> new PracticeSubtest(section.subtestId(), section.subtestName(),
                section.examTypeId(), section.examType(), section.available(), maximum(List.of(section)))).toList();
        int maximum = bySubject(category)
                ? subtests.stream().mapToInt(PracticeSubtest::maxQuestionCount).max().orElse(0)
                : maximum(sections);
        return new PracticeCategory(category, maximum, SECONDS_PER_QUESTION, available(sections), subtests, latest);
    }

    @Transactional
    public SessionResponse start(String email, String key, StartPracticeRequest request) {
        String category = request.category().toUpperCase(Locale.ROOT);
        if (request.topicId() != null || bySubject(category) != (request.subtestId() != null)) {
            throw new BusinessException(400, "INVALID_PRACTICE_SELECTION",
                    "Send category without topicId. subtestId is required for SEKOLAH and not accepted for other categories");
        }
        String selection = "category:" + category + ":" + request.subtestId() + ":" + request.questionCount();
        return exams.start(email, key, "PRACTICE", selection,
                () -> blueprint(category, request.subtestId(), request.questionCount()));
    }

    private Blueprint blueprint(String category, UUID subtestId, int count) {
        practice.holdPublications(category);
        var stock = practice.stock().stream().filter(section -> section.category().equals(category)).toList();
        var sections = subtestId == null
                ? mainExam(stock)
                : stock.stream().filter(section -> section.subtestId().equals(subtestId)).toList();
        if (count > maximum(sections)) {
            throw notReady();
        }
        var first = sections.getFirst();
        String title = title(subtestId == null
                ? first.categoryName()
                : first.examType() + " " + first.subtestName());
        var counts = allocate(sections, count);
        var chosen = new ArrayList<SessionSection>();
        for (var section : sections) {
            int questions = counts.get(section.subtestId());
            if (questions > 0) {
                chosen.add(new SessionSection(section.subtestId(), questions, section.sources()));
            }
        }
        return blueprints.create(new SessionBlueprint(first.examTypeId(), "PRACTICE", title, null, SECONDS_PER_QUESTION,
                "RECYCLE_OLDEST", chosen));
    }

    /** Nama jenis ujian dan mapel masing-masing boleh 120 karakter, sedangkan kolom judul hanya 180. */
    static String title(String name) {
        String title = "Latihan " + name;
        return title.length() <= MAX_TITLE ? title : title.substring(0, MAX_TITLE).strip();
    }

    /** Membagi soal sebanding dengan porsi admin (metode Sainte-Laguë) tanpa melebihi stok tiap subtes. */
    static LinkedHashMap<UUID, Integer> allocate(List<PracticeStock> sections, int count) {
        var counts = new LinkedHashMap<UUID, Integer>();
        sections.forEach(section -> counts.put(section.subtestId(), 0));
        for (int question = 0; question < count; question++) {
            PracticeStock next = null;
            for (var section : sections) {
                boolean open = counts.get(section.subtestId()) < section.available();
                if (open && (next == null || share(section, counts) > share(next, counts))) {
                    next = section;
                }
            }
            if (next == null) {
                throw notReady();
            }
            counts.merge(next.subtestId(), 1, Integer::sum);
        }
        return counts;
    }

    private static double share(PracticeStock section, LinkedHashMap<UUID, Integer> counts) {
        return section.weight() / (2.0 * counts.get(section.subtestId()) + 1);
    }

    /** Satu sesi hanya boleh berisi satu jenis ujian. Dipakai yang stoknya terbanyak. */
    private static List<PracticeStock> mainExam(List<PracticeStock> stock) {
        var exams = stock.stream().collect(Collectors.groupingBy(PracticeStock::examTypeId, LinkedHashMap::new, Collectors.toList()));
        List<PracticeStock> main = List.of();
        for (var exam : exams.values()) {
            if (available(exam) > available(main)) {
                main = exam;
            }
        }
        return main;
    }

    private static int available(List<PracticeStock> sections) {
        return sections.stream().mapToInt(PracticeStock::available).sum();
    }

    private static int maximum(List<PracticeStock> sections) {
        return sections.isEmpty() ? 0 : Math.min(sections.getFirst().examLimit(), available(sections));
    }

    private static boolean bySubject(String category) {
        return SUBJECT_CATEGORY.equals(category);
    }

    private static BusinessException notReady() {
        return new BusinessException(409, "POOL_NOT_READY", "Not enough published questions for this practice size");
    }
}
