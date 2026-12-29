package com.pasti_bisa.backend.modules.content.application;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import com.pasti_bisa.backend.modules.content.application.WorkbookParser.TemplateWorkbookV2;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.*;

/** Template V3: sheet berbahasa Indonesia dengan pemeriksaan otomatis di Excel dan di server. */
public interface WorkbookV3Format {
    int SCHEMA_VERSION = 3;

    byte[] template(TemplateWorkbookV2 definition) throws IOException;

    PackageInfo packageInfo(Path path) throws IOException;

    /** Hanya mengembalikan sheet yang berisi soal, dengan urutan sesuai definisi template. */
    List<ParsedSheet> parse(Path path, TemplateWorkbookV2 definition) throws IOException;

    /** Menyalin file asli, mewarnai sel yang bermasalah, dan menulis alasannya. */
    byte[] annotate(Path path, List<CandidateIssues> rows) throws IOException;

    static String examTypeLabel(TemplateWorkbookV2 definition) {
        return definition.categoryCode() + " - " + definition.examTypeCode();
    }

    record PackageInfo(String examType, String title, String year, String usageScope, String version) {}
}
