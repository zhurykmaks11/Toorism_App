package org.example.turism_app.controller;

import lombok.RequiredArgsConstructor;
import org.example.turism_app.dto.AuditLogResponse;
import org.example.turism_app.service.AuditService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Лаба №10 — JWT Audit: перегляд журналу аудиту.
 *
 * <ul>
 *   <li>{@code GET /api/audit} — усі записи, новіші першими; фільтри {@code ?username=}, {@code ?method=},
 *       {@code ?status=}, {@code ?limit=} (за замовчуванням 50, максимум 200). Лише ADMIN і SUPERADMIN.</li>
 *   <li>{@code GET /api/audit/{id}} — один запис. Лише ADMIN і SUPERADMIN.</li>
 *   <li>{@code GET /api/audit/me} — власні записи поточного користувача. Будь-хто з токеном.</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    @GetMapping
    public List<AuditLogResponse> search(@RequestParam(required = false) String username,
                                         @RequestParam(required = false) String method,
                                         @RequestParam(required = false) Integer status,
                                         @RequestParam(defaultValue = "50") int limit) {
        return auditService.search(username, method, status, limit);
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/me")
    public List<AuditLogResponse> myAudit(Authentication authentication,
                                          @RequestParam(defaultValue = "50") int limit) {
        return auditService.getByUser(authentication.getName(), limit);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    @GetMapping("/{id}")
    public AuditLogResponse getById(@PathVariable Long id) {
        return auditService.getById(id);
    }
}
