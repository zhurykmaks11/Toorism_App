package org.example.turism_app.dto;

import org.example.turism_app.model.AuditLog;

import java.time.LocalDateTime;

public record AuditLogResponse(
        Long id,
        String username,
        String method,
        String path,
        Integer status,
        String authType,
        Long durationMs,
        LocalDateTime createdAt
) {
    public static AuditLogResponse from(AuditLog a) {
        return new AuditLogResponse(a.getId(), a.getUsername(), a.getMethod(), a.getPath(),
                a.getStatus(), a.getAuthType(), a.getDurationMs(), a.getCreatedAt());
    }
}
