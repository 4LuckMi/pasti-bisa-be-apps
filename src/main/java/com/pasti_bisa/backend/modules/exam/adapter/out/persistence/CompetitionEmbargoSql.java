package com.pasti_bisa.backend.modules.exam.adapter.out.persistence;

/** One rule for every student query that reads a score, answer key, or explanation of a competition attempt. */
final class CompetitionEmbargoSql {
    /** True for a cohort (alias h) whose results are not announced yet. */
    static final String UNPUBLISHED_COHORT = """
            h.cohort_type IN ('EVENT','WEEKLY_CHALLENGE')
              AND (h.event_status<>'PUBLISHED' OR h.publication_at IS NULL OR h.publication_at>now())
            """;

    private CompetitionEmbargoSql() {}

    /** @param attemptId trusted column reference from the calling query, never user input */
    static String resultReleased(String attemptId) {
        return """
                NOT EXISTS (
                  SELECT 1 FROM attempt held JOIN leaderboard_cohort h ON h.id=held.leaderboard_cohort_id
                  WHERE held.id=%s AND %s)
                """.formatted(attemptId, UNPUBLISHED_COHORT);
    }
}
