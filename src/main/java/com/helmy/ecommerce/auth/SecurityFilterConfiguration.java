package com.helmy.ecommerce.auth;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import com.helmy.ecommerce.common.ApiRoutes;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

@Configuration
@EnableMethodSecurity
public class SecurityFilterConfiguration {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationFilter jwtFilter,
                                            AuthRateLimitFilter rateLimitFilter,
                                            SecurityResponses responses) throws Exception {
        return http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(headers -> headers
                        .referrerPolicy(policy -> policy.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
                        .frameOptions(frame -> frame.deny()))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, exception) ->
                                responses.write(response, 401, "Authentication required"))
                        .accessDeniedHandler((request, response, exception) ->
                                responses.write(response, 403, "Access denied")))
                .authorizeHttpRequests(rules -> rules
                        .requestMatchers(HttpMethod.POST, ApiRoutes.aliases(ApiRoutes.PUBLIC_AUTH.toArray(String[]::new))).permitAll()
                        .requestMatchers(HttpMethod.POST, ApiRoutes.aliases("/auth/logout")).hasAnyRole("USER", "ADMIN")
                        .requestMatchers(ApiRoutes.aliases("/admin/**", "/categories/admin", "/categories/admin/**",
                                "/product/admin", "/product/admin/**", "/orders/all", "/orders/admin/**", "/payment/admin/**")).hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, ApiRoutes.aliases("/categories", "/categories/**",
                                "/product", "/product/**")).permitAll()
                        .requestMatchers(ApiRoutes.aliases("/cart", "/cart/**", "/favourite", "/favourite/**", "/orders", "/orders/**", "/coupon/**",
                                "/payment/**", "/user", "/user/**", "/notifications", "/notifications/**")).hasAnyRole("USER", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/liveness", "/actuator/health/readiness").permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/metrics", "/actuator/metrics/**").hasRole("ADMIN")
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**").permitAll()
                        .anyRequest().denyAll())
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(rateLimitFilter, JwtAuthenticationFilter.class)
                .build();
    }

    @Bean
    FilterRegistrationBean<JwtAuthenticationFilter> jwtFilterRegistration(JwtAuthenticationFilter filter) {
        FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    FilterRegistrationBean<AuthRateLimitFilter> rateLimitFilterRegistration(AuthRateLimitFilter filter) {
        FilterRegistrationBean<AuthRateLimitFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }
}
