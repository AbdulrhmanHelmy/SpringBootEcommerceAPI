package com.helmy.ecommerce.auth;

import jakarta.servlet.FilterChain;
import com.helmy.ecommerce.common.ApiRoutes;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class AuthRateLimitFilter extends OncePerRequestFilter {
    private final AccountRateLimiter limiter;
    private final SecurityResponses responses;

    public AuthRateLimitFilter(AccountRateLimiter limiter, SecurityResponses responses) {
        this.limiter = limiter;
        this.responses = responses;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equals(request.getMethod()) || !ApiRoutes.canonical(request.getRequestURI().substring(request.getContextPath().length())).startsWith("/auth/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        if (!limiter.allow("ip:" + request.getRemoteAddr(), 30)) {
            response.setHeader("Retry-After", "60");
            responses.write(response, 429, "Too many authentication requests");
            return;
        }
        chain.doFilter(request, response);
    }
}
