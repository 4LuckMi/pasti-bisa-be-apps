package com.pasti_bisa.backend.modules.identity.domain;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

/** Aturan kata sandi baru. Login tidak memakainya, supaya akun lama tetap bisa masuk. */
public final class PasswordRules {
    public static final int MINIMUM_LENGTH = 8;
    /** Batas BCrypt dihitung dalam byte, bukan karakter. */
    private static final int MAXIMUM_BYTES = 72;
    /** Sama dengan daftar di form daftar frontend (register-model.ts). */
    private static final Set<String> COMMON = Set.of(
            "12345678", "123456789", "1234567890", "87654321", "11111111", "00000000", "88888888", "12341234",
            "11223344", "1q2w3e4r", "qwertyui", "qwerty123", "qwertyuiop", "abcd1234", "password", "password1",
            "password123", "admin123", "iloveyou", "sayangku", "bismillah", "indonesia", "indonesia123", "rahasia123",
            "pastisiap", "pastisiap123");

    private PasswordRules() {}

    /** Pesan untuk siswa, atau null jika kata sandi boleh dipakai. */
    public static String problem(String password) {
        if (password.length() < MINIMUM_LENGTH) {
            return "Kata sandi minimal 8 karakter";
        }
        if (COMMON.contains(password.toLowerCase(Locale.ROOT))) {
            return "Kata sandi ini mudah ditebak. Pilih yang lain";
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAXIMUM_BYTES) {
            return "Kata sandi maksimal 72 byte";
        }
        return null;
    }
}
