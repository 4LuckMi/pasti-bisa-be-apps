package com.pasti_bisa.backend.modules.content.domain;

import java.util.List;
import java.util.Set;
import com.pasti_bisa.backend.modules.content.domain.ContentModels.Question;

/** Bentuk sheet soal pada template V3. Bentuknya menentukan kolom dan aturan isi yang dipakai. */
public enum WorkbookSheetKind {
    /** Lima pilihan dengan satu kunci: TWK dan TIU. */
    SINGLE_KEY,
    /** Lima pilihan dengan skor 1 sampai 5: TKP. */
    SCORED,
    /** Empat tipe soal yang dipilih per baris: semua subtes SNBT. */
    MIXED;

    private static final Set<String> MIXED_SHEETS = Set.of("PU", "PPU", "PBM", "PK", "LBI", "LBE", "PM");

    public static WorkbookSheetKind of(String sheetName) {
        if (sheetName.equals("TKP")) {
            return SCORED;
        }
        return MIXED_SHEETS.contains(sheetName) ? MIXED : SINGLE_KEY;
    }

    public List<String> errors(Question question, boolean hasTopic) {
        return this == MIXED
                ? SnbtContentRules.errors(question, hasTopic)
                : SkdContentRules.errors(question, this == SCORED, hasTopic);
    }

    public boolean mentionsMissingPassage(String stem) {
        return switch (this) {
            case SCORED -> false;
            case SINGLE_KEY -> SkdContentRules.mentionsMissingPassage(stem);
            case MIXED -> SnbtContentRules.mentionsMissingPassage(stem);
        };
    }
}
