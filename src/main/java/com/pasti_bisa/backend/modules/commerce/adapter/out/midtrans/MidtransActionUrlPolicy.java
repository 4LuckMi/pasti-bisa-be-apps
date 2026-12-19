package com.pasti_bisa.backend.modules.commerce.adapter.out.midtrans;

import java.net.URI;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class MidtransActionUrlPolicy {
    private final Set<String> allowedHosts;

    MidtransActionUrlPolicy(@Value("${pastisiap.payment.midtrans.action-allowed-hosts:}") String allowedHosts) {
        this.allowedHosts = Arrays.stream(allowedHosts.split(","))
            .map(String::strip).filter(value -> !value.isEmpty()).map(value -> value.toLowerCase(Locale.ROOT))
            .collect(Collectors.toUnmodifiableSet());
    }

    URI requireAllowed(String value) {
        try {
            URI uri = URI.create(value);
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            boolean loopbackHttp = "http".equalsIgnoreCase(uri.getScheme()) && isLoopback(host);
            if ((!"https".equalsIgnoreCase(uri.getScheme()) && !loopbackHttp) || uri.getUserInfo() != null
                    || uri.getFragment() != null || !allowedHosts.contains(host)) {
                throw MidtransApiClient.providerError("Midtrans returned an untrusted action URL");
            }
            return uri;
        } catch (IllegalArgumentException e) {
            throw MidtransApiClient.providerError("Midtrans returned an invalid action URL");
        }
    }

    private static boolean isLoopback(String host) {
        return "localhost".equals(host) || "127.0.0.1".equals(host) || "::1".equals(host);
    }
}
