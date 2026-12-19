package com.pasti_bisa.backend.modules.commerce.domain;

public enum PaymentMethod {
    QRIS("qris", "QRIS", "QR_CODE"),
    BCA_VA("bca_va", "Virtual Account BCA", "VIRTUAL_ACCOUNT"),
    BNI_VA("bni_va", "Virtual Account BNI", "VIRTUAL_ACCOUNT"),
    BRI_VA("bri_va", "Virtual Account BRI", "VIRTUAL_ACCOUNT"),
    MANDIRI_BILL("echannel", "Mandiri Bill Payment", "BILL_PAYMENT"),
    GOPAY("gopay", "GoPay", "E_WALLET"),
    SHOPEEPAY("shopeepay", "ShopeePay", "E_WALLET"),
    CREDIT_CARD("credit_card", "Kartu kredit/debit", "CARD");

    private final String midtransCode;
    private final String displayName;
    private final String category;

    PaymentMethod(String midtransCode, String displayName, String category) {
        this.midtransCode = midtransCode;
        this.displayName = displayName;
        this.category = category;
    }

    public String midtransCode() {
        return midtransCode;
    }

    public String displayName() {
        return displayName;
    }

    public String category() {
        return category;
    }
}
