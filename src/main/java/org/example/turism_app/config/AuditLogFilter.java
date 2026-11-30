package org.example.turism_app.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.turism_app.service.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Журнал аудиту: для кожного запиту до /api/** фіксує, хто, що і з яким результатом зробив.
 * Лаба №4 — запис у консоль; лаба №10 — також збереження в таблицю audit_log.
 */
final class AuditLogFilter extends OncePerRequestFilter {

    private static final Logger AUDIT = LoggerFactory.getLogger("AUDIT");

    private final AuditService auditService;

    AuditLogFilter(AuditService auditService) {
        this.auditService = auditService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        long start = System.currentTimeMillis();
        try {
            filterChain.doFilter(request, response);
        } finally {
            String uri = request.getRequestURI() + (request.getQueryString() != null ? "?" + request.getQueryString() : "");
            String user = currentUser();
            long duration = System.currentTimeMillis() - start;
            AUDIT.info("user={} | {} {} | status={} | {} ms", user, request.getMethod(), uri, response.getStatus(), duration);
            try {
                auditService.record(user, request.getMethod(), uri, response.getStatus(), authType(request), duration);
            } catch (RuntimeException e) {
                AUDIT.warn("Не вдалося зберегти запис аудиту в БД: {}", e.getMessage());
            }
        }
    }

    private static String currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return "anonymous";
        }
        return auth.getName();
    }

    /** Як користувач увійшов: JWT (Bearer), BASIC або NONE. Сам токен / пароль не зберігаються. */
    private static String authType(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null) {
            return "NONE";
        }
        if (header.startsWith("Bearer ")) {
            return "JWT";
        }
        if (header.startsWith("Basic ")) {
            return "BASIC";
        }
        return "OTHER";
    }
}
