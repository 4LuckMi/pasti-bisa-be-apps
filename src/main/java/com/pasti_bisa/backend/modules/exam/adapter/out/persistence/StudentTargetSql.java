package com.pasti_bisa.backend.modules.exam.adapter.out.persistence;

final class StudentTargetSql {
    /** Kode kategori ujian dari target di profil siswa :email. NULL jika target belum dipilih. */
    static final String CATEGORY = """
            (SELECT CASE target.kind WHEN 'CAMPUS' THEN 'UTBK' WHEN 'CIVIL_SERVICE' THEN 'CPNS'
                WHEN 'ACADEMY' THEN 'KEDINASAN' WHEN 'SCHOOL' THEN 'SEKOLAH' END
              FROM app_user account
              JOIN user_profile profile ON profile.user_id=account.id
              JOIN target ON target.id=profile.target_id
              WHERE account.email_canonical=:email)
            """;

    private StudentTargetSql() {}
}
