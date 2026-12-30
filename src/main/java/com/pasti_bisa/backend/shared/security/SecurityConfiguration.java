package com.pasti_bisa.backend.shared.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import java.util.Arrays;
import java.util.List;
import com.pasti_bisa.backend.modules.identity.adapter.in.web.PastiSiapOidcUserService;
import com.pasti_bisa.backend.modules.identity.application.UserRepository;

@Configuration
@EnableMethodSecurity
public class SecurityConfiguration {
	@Bean
	PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

	@Bean
	UserDetailsService userDetailsService(UserRepository users) {
		return email -> {
			var account = users.findPasswordAccount(email)
					.orElseThrow(() -> new UsernameNotFoundException("Password login unavailable"));
			return org.springframework.security.core.userdetails.User.withUsername(account.email())
					.password(account.passwordHash()).roles(account.roles().toArray(String[]::new)).build();
		};
	}

	@Bean
	DaoAuthenticationProvider daoAuthenticationProvider(UserDetailsService users, PasswordEncoder encoder) {
		var provider = new DaoAuthenticationProvider(users);
		provider.setPasswordEncoder(encoder);
		return provider;
	}

	@Bean
	AuthenticationManager authenticationManager(DaoAuthenticationProvider provider) {
		return new ProviderManager(provider);
	}

	@Bean
	SecurityContextRepository securityContextRepository() {
		return new HttpSessionSecurityContextRepository();
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource(
			@Value("${pastisiap.cors.allowed-origins:http://localhost:3000,http://localhost:5173}") String allowedOrigins) {
		var origins = Arrays.stream(allowedOrigins.split(","))
				.map(String::trim)
				.filter(origin -> !origin.isBlank())
				.toList();
		if (origins.isEmpty() || origins.contains("*")) {
			throw new IllegalArgumentException("CORS allowed origins must contain explicit frontend origins");
		}

		var configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(origins);
		configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		configuration.setAllowedHeaders(List.of("Accept", "Content-Type", "X-CSRF-TOKEN", "X-XSRF-TOKEN", "Idempotency-Key"));
		configuration.setExposedHeaders(List.of("X-Request-ID"));
		configuration.setAllowCredentials(true);
		configuration.setMaxAge(3600L);

		var source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", configuration);
		return source;
	}

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http,
			SecurityContextRepository securityContextRepository,
			CorsConfigurationSource corsConfigurationSource,
			PastiSiapOidcUserService oidcUserService,
			DaoAuthenticationProvider daoProvider,
			ObjectProvider<ClientRegistrationRepository> oauthClients,
			ApiSecurityErrorHandler apiErrors,
			AccountSecurityState accountStates,
			@Value("${pastisiap.deployment-environment:local}") String deploymentEnvironment,
			@Value("${pastisiap.auth.success-redirect:/}") String successRedirect) throws Exception {
		http
				.addFilterBefore(new AccountSessionGuard(accountStates,apiErrors),org.springframework.security.web.access.intercept.AuthorizationFilter.class)
				.authenticationProvider(daoProvider)
				.securityContext(context -> context.securityContextRepository(securityContextRepository))
				.cors(cors -> cors.configurationSource(corsConfigurationSource))
				.authorizeHttpRequests(authorize -> {
					if (deploymentEnvironment.equalsIgnoreCase("local")) {
						authorize.requestMatchers("/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll();
					} else {
						authorize.requestMatchers("/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").hasRole("PLATFORM_ADMIN");
					}
					authorize.requestMatchers("/actuator/health", "/actuator/health/**", "/api/v1/health", "/api/v1/csrf", "/oauth2/**", "/login/oauth2/**").permitAll()
						.requestMatchers(org.springframework.http.HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login").permitAll()
						.requestMatchers(org.springframework.http.HttpMethod.POST, "/api/v1/visitor-events").permitAll()
						.requestMatchers(org.springframework.http.HttpMethod.POST, "/api/v1/payments/webhooks/midtrans").permitAll()
						.requestMatchers(org.springframework.http.HttpMethod.GET, "/api/v1/plans").permitAll()
						.requestMatchers("/api/v1/admin/**").hasRole("PLATFORM_ADMIN")
						.requestMatchers(org.springframework.http.HttpMethod.GET, "/api/v1/staff/upload-history").hasAnyRole("QUESTION_STAFF","PLATFORM_ADMIN")
                        .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/v1/staff/workbook-imports/*/trash", "/api/v1/staff/workbook-imports/*/restore", "/api/v1/staff/imports/*/trash", "/api/v1/staff/imports/*/restore").hasAnyRole("QUESTION_STAFF","PLATFORM_ADMIN")
						.requestMatchers("/api/v1/staff/**").hasRole("QUESTION_STAFF")
						.anyRequest().authenticated();
				})
				.exceptionHandling(errors -> errors
						.defaultAuthenticationEntryPointFor(apiErrors,
								request -> request.getRequestURI().startsWith("/api/"))
						.accessDeniedHandler(apiErrors))
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
				.csrf(csrf -> csrf.ignoringRequestMatchers("/api/v1/payments/webhooks/midtrans"))
				.headers(headers -> headers
						.contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'self'; object-src 'none'; frame-ancestors 'none'; base-uri 'self'; img-src 'self' data:; style-src 'self' 'unsafe-inline'; script-src 'self' 'unsafe-inline'"))
						.referrerPolicy(referrer -> referrer.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
						.addHeaderWriter(new StaticHeadersWriter("Permissions-Policy", "camera=(), microphone=(), geolocation=(), payment=()")))
				.httpBasic(basic -> basic.disable())
				.formLogin(form -> form.disable())
				.logout(logout -> logout
						.logoutUrl("/api/v1/auth/logout")
						.logoutSuccessHandler((request, response, authentication) -> response.setStatus(204)));
		if (oauthClients.getIfAvailable() != null) {
			http.oauth2Login(oauth -> oauth
						.userInfoEndpoint(userInfo -> userInfo.oidcUserService(oidcUserService))
						.successHandler((request,response,authentication)->{
							AccountSessionGuard.bind(request,authentication,accountStates);
							new org.springframework.security.web.DefaultRedirectStrategy().sendRedirect(request,response,successRedirect);
						}));
		}
		return http.build();
	}
}
