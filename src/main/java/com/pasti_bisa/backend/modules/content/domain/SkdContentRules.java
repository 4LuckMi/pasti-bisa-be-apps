package com.pasti_bisa.backend.modules.content.domain;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import com.pasti_bisa.backend.modules.content.domain.ContentModels.Option;
import com.pasti_bisa.backend.modules.content.domain.ContentModels.Question;

/** Aturan isi soal CPNS SKD pada template V3. Aturan yang sama tertulis sebagai rumus di file Excel-nya. */
public final class SkdContentRules {
    public static final int OPTION_COUNT = 5;
    public static final int MIN_STEM_LENGTH = 10;
    public static final int MIN_EXPLANATION_LENGTH = 30;
    /** Soal sepanjang ini dianggap sudah memuat bacaannya sendiri. */
    public static final int INLINE_PASSAGE_LENGTH = 200;
    public static final String SCAN_SYMBOLS = "\u00AE\u00A9\u00BB\u00AB\uFFFD";

    /** Nilai jawaban benar TWK dan TIU. Pilihan TKP bernilai 1 sampai 5. */
    public static final BigDecimal KEY_SCORE = BigDecimal.valueOf(5);

    private static final List<BigDecimal> SCORES = Stream.of("1", "2", "3", "4", "5").map(BigDecimal::new).toList();
    private static final Pattern OPTION_PREFIX = Pattern.compile("^(?:[.,;:)]|.\\. |[A-Ea-e]\\) )");
    private static final Pattern EXPLANATION_START = Pattern.compile("^Jawaban: ([A-E])\\.");
    private static final Pattern IMAGE_REFERENCE = Pattern.compile("\\b(gambar|grafik) (berikut|di (atas|bawah|samping))\\b");
    private static final Pattern PASSAGE_REFERENCE = Pattern.compile("\\b(teks|bacaan|paragraf) (di atas|tersebut)\\b");

    private SkdContentRules() {}

    /** TKP memakai skor 1 sampai 5 per pilihan, subtes lain memakai satu kunci. */
    public static List<String> errors(Question question, boolean scored, boolean hasTopic) {
        var errors = new LinkedHashSet<String>();
        if (!hasTopic) {
            errors.add("TOPIC_REQUIRED");
        }
        checkStem(question, errors);
        checkOptions(question.options(), errors);
        String key = scored ? topScoredOption(question.options(), errors) : singleKey(question.options(), errors);
        checkExplanation(question.explanation(), key, errors);
        if (hasScanSymbol(question)) {
            errors.add("SCAN_SYMBOLS");
        }
        if (errors.isEmpty()) {
            errors.addAll(QuestionValidator.publicationErrors(question));
        }
        return List.copyOf(errors);
    }

    public static boolean mentionsImage(String text) {
        return IMAGE_REFERENCE.matcher(normalize(text)).find();
    }

    public static boolean mentionsMissingPassage(String text) {
        return text.length() < INLINE_PASSAGE_LENGTH && PASSAGE_REFERENCE.matcher(normalize(text)).find();
    }

    public static boolean hasScanSymbol(String text) {
        return text != null && text.chars().anyMatch(character -> SCAN_SYMBOLS.indexOf(character) >= 0);
    }

    public static String normalize(String text) {
        return collapse(text).toLowerCase(Locale.ROOT);
    }

    private static String collapse(String text) {
        return text == null ? "" : text.strip().replaceAll("\\s+", " ");
    }

    static void checkStem(Question question, Set<String> errors) {
        String stem = normalize(question.stemText());
        if (stem.length() < MIN_STEM_LENGTH && !question.imageTargets().contains("STEM")) {
            errors.add(stem.isEmpty() ? "STEM_MISSING" : "STEM_TOO_SHORT");
        }
        if (stem.contains(" b. ") && stem.contains(" c. ")) {
            errors.add("OPTIONS_IN_STEM");
        }
    }

    private static void checkOptions(List<Option> options, Set<String> errors) {
        long filled = options.stream().filter(option -> option.hasImage() || !collapse(option.text()).isEmpty()).count();
        if (options.size() != OPTION_COUNT || filled != OPTION_COUNT) {
            errors.add("OPTIONS_INCOMPLETE");
        }
        checkOptionTexts(options, errors);
    }

    static void checkOptionTexts(List<Option> options, Set<String> errors) {
        var texts = new HashSet<String>();
        for (var option : options) {
            String text = collapse(option.text());
            if (text.isEmpty()) {
                continue;
            }
            // Huruf besar-kecil dibedakan karena soal ejaan memakainya sebagai pembeda.
            if (!option.hasImage() && !texts.add(text)) {
                errors.add("OPTIONS_DUPLICATE");
            }
            if (OPTION_PREFIX.matcher(text).find()) {
                errors.add("OPTION_PREFIX");
            }
        }
    }

    public static BigDecimal keyWeight(boolean correct) {
        return correct ? KEY_SCORE : BigDecimal.ZERO;
    }

    /** Kode error skor TKP. Kosong kalau skor 1 sampai 5 lengkap dan kuncinya bernilai 5. */
    public static List<String> scoreErrors(List<Option> options) {
        var errors = new LinkedHashSet<String>();
        topScoredOption(options, errors);
        return List.copyOf(errors);
    }

    private static String topScoredOption(List<Option> options, Set<String> errors) {
        var keys = options.stream().filter(Option::correct).toList();
        var scores = options.stream().map(option -> new BigDecimal(option.weight().stripTrailingZeros().toPlainString())).sorted().toList();
        if (!scores.equals(SCORES) || keys.size() != 1 || keys.getFirst().weight().compareTo(SCORES.getLast()) != 0) {
            errors.add("SCORES_INVALID");
            return null;
        }
        return keys.getFirst().code();
    }

    static String singleKey(List<Option> options, Set<String> errors) {
        var keys = options.stream().filter(Option::correct).toList();
        if (keys.size() != 1) {
            errors.add("INVALID_ANSWER_KEY");
            return null;
        }
        if (options.stream().anyMatch(option -> option.correct() != (option.weight().signum() > 0))) {
            errors.add("OPTION_WEIGHT_INVALID");
        }
        return keys.getFirst().code();
    }

    private static void checkExplanation(String explanation, String key, Set<String> errors) {
        if (!checkExplanationLength(explanation, errors)) {
            return;
        }
        var start = EXPLANATION_START.matcher(collapse(explanation));
        if (!start.find()) {
            errors.add("EXPLANATION_PREFIX");
        } else if (key != null && !start.group(1).equals(key)) {
            errors.add("EXPLANATION_KEY_MISMATCH");
        }
    }

    /** Mengembalikan false kalau pembahasan kosong, jadi awalannya tidak perlu diperiksa. */
    static boolean checkExplanationLength(String explanation, Set<String> errors) {
        String text = collapse(explanation);
        if (text.isEmpty()) {
            errors.add("EXPLANATION_MISSING");
            return false;
        }
        if (text.length() < MIN_EXPLANATION_LENGTH) {
            errors.add("EXPLANATION_TOO_SHORT");
        }
        return true;
    }

    static boolean hasScanSymbol(Question question) {
        return hasScanSymbol(question.stemText())
                || hasScanSymbol(question.explanation())
                || question.options().stream().anyMatch(option -> hasScanSymbol(option.text()));
    }
}
