package com.helmy.ecommerce.auth;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class JWTFilterTest {
    private final SessionService sessions = mock(SessionService.class);
    private final JwtService jwt = new JwtService(randomKey(), 900, "test-issuer");
    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwt, sessions, new SecurityResponses(new ObjectMapper()));

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void forwardsRequestsWithExistingAuthentication() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("principal", null, List.of()));
        var request = new MockHttpServletRequest("GET", "/user");
        request.addHeader("Authorization", "Bearer malformed");
        var chain = new MockFilterChain();
        filter.doFilter(request, new MockHttpServletResponse(), chain);
        assertThat(chain.getRequest()).isSameAs(request);
        verifyNoInteractions(sessions);
    }

    @Test
    void failsClosedWhenSessionDatabaseIsUnavailable() throws Exception {
        when(sessions.authenticate(1L, 2L)).thenThrow(new DataAccessResourceFailureException("database detail"));
        var request = new MockHttpServletRequest("GET", "/user");
        request.addHeader("Authorization", "Bearer " + jwt.generateToken(1L, 2L));
        var response = new MockHttpServletResponse();
        var chain = new MockFilterChain();
        filter.doFilter(request, response, chain);
        assertThat(response.getStatus()).isEqualTo(503);
        assertThat(response.getContentAsString()).doesNotContain("database detail");
        assertThat(chain.getRequest()).isNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    private static String randomKey() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }
}
