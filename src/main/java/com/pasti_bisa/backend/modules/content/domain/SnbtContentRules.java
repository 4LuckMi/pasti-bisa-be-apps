package com.pasti_bisa.backend.modules.content.domain;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import com.pasti_bisa.backend.modules.content.domain.ContentModels.Option;
import com.pasti_bisa.backend.modules.content.domain.ContentModels.Question;

/** Aturan isi soal UTBK SNBT pada template V3. Aturan yang sama tertulis sebagai rumus di file Excel-nya. */
public final class SnbtContentRules {
    public static final int MIN_MULTIPLE_OPTIONS = 4;
    public static final int MIN_STATEMENTS = 2;
    public static final int MAX_INTEGER_DIGITS = 12;
    public static final int MAX_DECIMAL_DIGITS = 6;

    private static final Pattern LETTERS = Pattern.compile("[A-E](?:,[A-E])*");
    private static final Pattern TRUTHS = Pattern.compile("(?:BENAR|SALAH)(?:,(?:BENAR|SALAH))*");
    private static final Pattern NUMBER = Pattern.compile("-?\\d{1," + MAX_INTEGER_DIGITS + "}(?:,\\d{1," + MAX_DECIMAL_DIGITS + "})?");
    private static final Pattern EXPLANATION_START = Pattern.compile("^Jawaban: ([^.]+)\\.");
    private static final Pattern ENGLISH_PASSAGE = Pattern.compile("\\bthe (passage|text)\\b");

    private SnbtContentRules() {}

    public static List<String> errors(Question question, boolean hasTopic) {
        var errors = new LinkedHashSet<String>();
        if (!hasTopic) {
            errors.add("TOPIC_REQUIRED");
        }
        SkdContentRules.checkStem(question, errors);
        checkOptions(question, errors);
        boolean validKey = checkKey(question, errors);
        checkExplanation(question, validKey, errors);
        if (SkdContentRules.hasScanSymbol(question)) {
            errors.add("SCAN_SYMBOLS");
        }
        if (errors.isEmpty()) {
            errors.addAll(QuestionValidator.publicationErrors(question));
        }
        return List.copyOf(errors);
    }

    public static boolean mentionsMissingPassage(String stem) {
        return SkdContentRules.mentionsMissingPassage(stem)
                || stem.length() < SkdContentRules.INLINE_PASSAGE_LENGTH && ENGLISH_PASSAGE.matcher(SkdContentRules.normalize(stem)).find();
    }

    /** Membaca kunci seperti "D" atau "A,C". Hasilnya kosong kalau formatnya salah atau ada huruf berulang. */
    public static Set<String> letters(String key) {
        String value = compact(key);
        if (!LETTERS.matcher(value).matches()) {
            return Set.of();
        }
        var letters = List.of(value.split(","));
        var unique = new LinkedHashSet<>(letters);
        return unique.size() == letters.size() ? unique : Set.of();
    }

    /** Membaca kunci seperti "Benar,Salah,Benar". */
    public static List<Boolean> truths(String key) {
        String value = compact(key);
        if (!TRUTHS.matcher(value).matches()) {
            return List.of();
        }
        return Arrays.stream(value.split(",")).map("BENAR"::equals).toList();
    }

    /** Membaca angka dengan koma desimal. Titik ditolak karena bisa berarti ribuan. */
    public static Optional<BigDecimal> number(String key) {
        String value = compact(key);
        return NUMBER.matcher(value).matches() ? Optional.of(new BigDecimal(value.replace(',', '.'))) : Optional.empty();
    }

    private static void checkOptions(Question question, Set<String> errors) {
        var options = question.options();
        switch (question.answerType()) {
            case "TRUE_FALSE_MATRIX" -> require(options.size() >= MIN_STATEMENTS, "STATEMENTS_INCOMPLETE", errors);
            case "NUMERIC_SHORT_ANSWER" -> require(options.isEmpty(), "NUMERIC_OPTIONS_NOT_ALLOWED", errors);
            case "SINGLE_CHOICE" -> require(options.size() == SkdContentRules.OPTION_COUNT, "OPTIONS_INCOMPLETE", errors);
            default -> require(options.size() >= MIN_MULTIPLE_OPTIONS, "MULTIPLE_OPTIONS_INCOMPLETE", errors);
        }
        for (int index = 0; index < options.size(); index++) {
            require(options.get(index).code().equals(String.valueOf((char) ('A' + index))), "OPTIONS_GAP", errors);
        }
        SkdContentRules.checkOptionTexts(options, errors);
    }

    private static boolean checkKey(Question question, Set<String> errors) {
        var payload = question.answerPayload();
        return switch (question.answerType()) {
            case "TRUE_FALSE_MATRIX" -> require(payload != null && payload.isObject() && payload.size() == question.options().size()
                    && question.options().stream().allMatch(option -> payload.path(option.code()).isBoolean()), "MATRIX_KEY_INVALID", errors);
            case "NUMERIC_SHORT_ANSWER" -> require(payload != null && payload.path("value").isNumber(), "NUMERIC_KEY_INVALID", errors);
            case "SINGLE_CHOICE" -> SkdContentRules.singleKey(question.options(), errors) != null;
            default -> require(correctLetters(question).size() >= 2, "MULTIPLE_KEY_INVALID", errors);
        };
    }

    private static void checkExplanation(Question question, boolean validKey, Set<String> errors) {
        if (!SkdContentRules.checkExplanationLength(question.explanation(), errors)) {
            return;
        }
        var start = EXPLANATION_START.matcher(question.explanation().strip());
        if (!start.find()) {
            errors.add("EXPLANATION_PREFIX");
        } else if (validKey) {
            require(matchesKey(question, start.group(1)), "EXPLANATION_KEY_MISMATCH", errors);
        }
    }

    private static boolean matchesKey(Question question, String written) {
        return switch (question.answerType()) {
            case "TRUE_FALSE_MATRIX" -> truths(written).equals(question.options().stream()
                    .map(option -> question.answerPayload().get(option.code()).asBoolean()).toList());
            case "NUMERIC_SHORT_ANSWER" -> number(written)
                    .filter(value -> value.compareTo(question.answerPayload().get("value").decimalValue()) == 0).isPresent();
            default -> letters(written).equals(correctLetters(question));
        };
    }

    private static Set<String> correctLetters(Question question) {
        return question.options().stream().filter(Option::correct).map(Option::code).collect(Collectors.toSet());
    }

    private static boolean require(boolean valid, String code, Set<String> errors) {
        if (!valid) {
            errors.add(code);
        }
        return valid;
    }

    private static String compact(String key) {
        return key == null ? "" : key.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }
}
