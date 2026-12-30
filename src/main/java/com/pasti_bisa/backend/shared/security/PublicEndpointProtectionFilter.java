package com.pasti_bisa.backend.shared.security;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;
import com.pasti_bisa.backend.shared.web.ApiRequestLoggingFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class PublicEndpointProtectionFilter extends OncePerRequestFilter {
    private static final int MAX_PUBLIC_JSON_BYTES = 16 * 1024;
    private static final Map<String, Rule> RULES = Map.of(
            "/api/v1/auth/login", new Rule("auth-login-ip", 30, Duration.ofMinutes(15)),
            "/api/v1/auth/register", new Rule("auth-register-ip", 100, Duration.ofHours(1)),
            "/api/v1/visitor-events", new Rule("visitor-event-ip", 120, Duration.ofMinutes(1)),
            "/api/v1/payments/webhooks/midtrans", new Rule("midtrans-webhook-ip", 120, Duration.ofMinutes(1)));
    private final RequestRateLimiter limiter;
    private final JsonMapper json;

    public PublicEndpointProtectionFilter(RequestRateLimiter limiter, JsonMapper json) {
        this.limiter = limiter;
        this.json = json;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getMethod().equals("POST") || !RULES.containsKey(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Rule rule = RULES.get(request.getRequestURI());
        var decision = limiter.acquire(rule.scope(), request.getRemoteAddr(), rule.limit(), rule.window());
        if (!decision.allowed()) {
            reject(request, response, 429, "RATE_LIMITED", "Too many requests; retry later",
                    decision.retryAfterSeconds());
            return;
        }
        if (request.getContentLengthLong() > MAX_PUBLIC_JSON_BYTES) {
            reject(request, response, 413, "PAYLOAD_TOO_LARGE", "Public request body is too large", 0);
            return;
        }
        byte[] body = request.getInputStream().readNBytes(MAX_PUBLIC_JSON_BYTES + 1);
        if (body.length > MAX_PUBLIC_JSON_BYTES) {
            reject(request, response, 413, "PAYLOAD_TOO_LARGE", "Public request body is too large", 0);
            return;
        }
        chain.doFilter(new CachedBodyRequest(request, body), response);
    }

    private void reject(HttpServletRequest request, HttpServletResponse response, int status, String code,
            String message, long retryAfter) throws IOException {
        String requestId = ApiRequestLoggingFilter.requestId(request);
        request.setAttribute(ApiRequestLoggingFilter.ERROR_CODE, code);
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader("X-Request-ID", requestId);
        if (retryAfter > 0) response.setHeader("Retry-After", Long.toString(retryAfter));
        json.writeValue(response.getOutputStream(), Map.of("code", code, "message", message,
                "fieldErrors", Map.of(), "requestId", requestId));
    }

    private record Rule(String scope, int limit, Duration window) {}

    private static final class CachedBodyRequest extends HttpServletRequestWrapper {
        private final byte[] body;

        private CachedBodyRequest(HttpServletRequest request, byte[] body) {
            super(request);
            this.body = body;
        }

        @Override
        public ServletInputStream getInputStream() {
            var input = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override public boolean isFinished() { return input.available() == 0; }
                @Override public boolean isReady() { return true; }
                @Override public void setReadListener(ReadListener listener) {}
                @Override public int read() { return input.read(); }
                @Override public int read(byte[] bytes, int offset, int length) { return input.read(bytes, offset, length); }
            };
        }

        @Override
        public java.io.BufferedReader getReader() {
            return new java.io.BufferedReader(new java.io.InputStreamReader(getInputStream(),
                    getCharacterEncoding() == null ? java.nio.charset.StandardCharsets.UTF_8
                            : java.nio.charset.Charset.forName(getCharacterEncoding())));
        }
    }
}
