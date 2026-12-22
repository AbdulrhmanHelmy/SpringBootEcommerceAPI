package com.helmy.ecommerce.auth;

import com.helmy.ecommerce.user.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import com.helmy.ecommerce.common.ApiRoutes;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.TransactionException;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwt;
    private final SessionService sessions;
    private final SecurityResponses responses;

    public JwtAuthenticationFilter(JwtService jwt, SessionService sessions, SecurityResponses responses) {
        this.jwt = jwt;
        this.sessions = sessions;
        this.responses = responses;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return ApiRoutes.isPublicAuth(request.getMethod(), path);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                Claims claims = jwt.parse(header.substring(7));
                Long sessionId = Long.valueOf(claims.getId());
                User user = sessions.authenticate(Long.valueOf(claims.getSubject()), sessionId);
                var authentication = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
                authentication.setDetails(sessionId);
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (JwtException | IllegalArgumentException | AuthenticationException exception) {
                SecurityContextHolder.clearContext();
                responses.write(response, HttpServletResponse.SC_UNAUTHORIZED, "Invalid authentication credentials");
                return;
            } catch (DataAccessException | TransactionException exception) {
                SecurityContextHolder.clearContext();
                responses.write(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Authentication service unavailable");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
