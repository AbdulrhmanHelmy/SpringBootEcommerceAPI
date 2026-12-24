package com.helmy.ecommerce.auth;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.ObjectMapper;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthRateLimitFilterTest {
    private final AccountRateLimiter limiter = mock(AccountRateLimiter.class);
    private final AuthRateLimitFilter filter = new AuthRateLimitFilter(limiter, new SecurityResponses(new ObjectMapper()));

    @Test
    void publicAuthenticationThrottlesActualRemoteAddressAndIgnoresForwardedHeader() throws Exception {
        var request = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        request.setContextPath("/api");
        request.setRemoteAddr("192.0.2.1");
        request.addHeader("X-Forwarded-For", "192.0.2.2");
        when(limiter.allow("ip:192.0.2.1", 30)).thenReturn(false);
        var response = new MockHttpServletResponse();
        var chain = new MockFilterChain();
        filter.doFilter(request, response, chain);
        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(response.getHeader("Retry-After")).isEqualTo("60");
        assertThat(chain.getRequest()).isNull();
        verify(limiter).allow("ip:192.0.2.1", 30);
    }

    @Test
    void catalogAndNonPostRequestsDoNotConsumeAuthenticationLimit() throws Exception {
        for (var request : new MockHttpServletRequest[]{new MockHttpServletRequest("GET", "/v1/auth/login"),
                new MockHttpServletRequest("POST", "/v1/orders/checkout")}) {
            var chain = new MockFilterChain();
            filter.doFilter(request, new MockHttpServletResponse(), chain);
            assertThat(chain.getRequest()).isSameAs(request);
        }
        verifyNoInteractions(limiter);
    }
}
