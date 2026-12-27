package com.pasti_bisa.backend.modules.commerce.domain;

import java.util.Locale;
import java.util.regex.Pattern;
import com.pasti_bisa.backend.shared.web.BusinessException;

public final class VoucherCode {
    private static final Pattern FORMAT = Pattern.compile("[A-Z0-9][A-Z0-9_-]{1,39}");

    private VoucherCode() {}

    public static String normalize(String value) {
        String code = value.strip().toUpperCase(Locale.ROOT);
        if (!FORMAT.matcher(code).matches()) {
            throw new BusinessException(400, "INVALID_VOUCHER_CODE", "Voucher code must have 2 to 40 letters, digits, hyphens or underscores");
        }
        return code;
    }
}
