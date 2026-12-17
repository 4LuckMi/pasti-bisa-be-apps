package com.pasti_bisa.backend.shared.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.filter.CorsFilter;

class SecurityConfigurationCorsTests {
	private final SecurityConfiguration security = new SecurityConfiguration();

	@Test
	void allowedFrontendCanPreflightCredentialedMutation() throws Exception {
		var request = new MockHttpServletRequest("OPTIONS", "/api/v1/auth/login");
		request.addHeader("Origin", "http://localhost:3000");
		request.addHeader("Access-Control-Request-Method", "POST");
		request.addHeader("Access-Control-Request-Headers", "Content-Type,X-CSRF-TOKEN");
		var response = new MockHttpServletResponse();

		new CorsFilter(security.corsConfigurationSource("http://localhost:3000,http://localhost:5173"))
				.doFilter(request, response, new MockFilterChain());

		assertThat(response.getStatus()).isEqualTo(200);
		assertThat(response.getHeader("Access-Control-Allow-Origin")).isEqualTo("http://localhost:3000");
		assertThat(response.getHeader("Access-Control-Allow-Credentials")).isEqualTo("true");
		assertThat(response.getHeader("Access-Control-Allow-Methods")).contains("POST");
		assertThat(response.getHeader("Access-Control-Allow-Headers")).containsIgnoringCase("content-type");
		assertThat(response.getHeader("Access-Control-Allow-Headers")).containsIgnoringCase("x-csrf-token");
	}

	@Test
	void unknownFrontendIsRejected() throws Exception {
		var request = new MockHttpServletRequest("OPTIONS", "/api/v1/auth/login");
		request.addHeader("Origin", "https://untrusted.example");
		request.addHeader("Access-Control-Request-Method", "POST");
		var response = new MockHttpServletResponse();

		new CorsFilter(security.corsConfigurationSource("http://localhost:3000"))
				.doFilter(request, response, new MockFilterChain());

		assertThat(response.getStatus()).isEqualTo(403);
		assertThat(response.getHeader("Access-Control-Allow-Origin")).isNull();
	}

	@Test
	void wildcardOriginIsRejectedForCredentialedSessions() {
		assertThatThrownBy(() -> security.corsConfigurationSource("*"))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("explicit frontend origins");
	}
}
