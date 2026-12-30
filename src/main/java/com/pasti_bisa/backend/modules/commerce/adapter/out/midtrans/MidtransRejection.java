package com.pasti_bisa.backend.modules.commerce.adapter.out.midtrans;

import java.net.http.HttpHeaders;
import java.util.List;
import java.util.stream.Collectors;
import tools.jackson.databind.JsonNode;

/**
 * Ringkasan balasan Midtrans yang ditolak, aman untuk log. Isi balasan tidak dicatat karena bisa memuat data pembayaran
 * atau siswa. Yang dicatat hanya pesan penolakan, nama field, dan jenis isinya.
 */
final class MidtransRejection {
    private static final int MAX_MESSAGE = 200;
    private static final List<String> MESSAGE_FIELDS = List.of("status_message", "message", "error_messages");

    private MidtransRejection() {}

    /** body null berarti balasannya bukan JSON. */
    static String describe(HttpHeaders headers, JsonNode body) {
        String type = headers.firstValue("Content-Type").map(MidtransRejection::clean).orElse("UNKNOWN");
        if (body == null) {
            return "contentType=" + type + " body=NOT_JSON";
        }
        String fields = body.propertyNames().stream().limit(12).map(MidtransRejection::clean)
                .collect(Collectors.joining(","));
        return "contentType=" + type + " message=\"" + message(body) + "\" fields=[" + fields + "]";
    }

    private static String message(JsonNode body) {
        for (String field : MESSAGE_FIELDS) {
            var node = body.path(field);
            String text = node.isString() ? node.asString() : "";
            if (node.isArray()) {
                text = node.valueStream().filter(JsonNode::isString).map(JsonNode::asString)
                        .collect(Collectors.joining("; "));
            }
            if (!text.isBlank()) {
                return clean(text);
            }
        }
        return "NONE";
    }

    /** Menyamarkan email, deretan angka panjang, dan token, lalu membuang karakter yang bisa memalsukan baris log. */
    private static String clean(String text) {
        String safe = text.replaceAll("[\\p{Cntrl}\"]", " ")
                .replaceAll("\\S+@\\S+", "[email]")
                .replaceAll("\\+?\\d[\\d -]{6,}\\d", "[angka]")
                .replaceAll("[A-Za-z0-9_-]{24,}", "[token]")
                .strip();
        return safe.length() > MAX_MESSAGE ? safe.substring(0, MAX_MESSAGE) : safe;
    }
}
