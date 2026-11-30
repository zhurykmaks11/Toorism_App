package org.example.turism_app.service;

import lombok.RequiredArgsConstructor;
import org.example.turism_app.dto.AuditLogResponse;
import org.example.turism_app.exception.NotFoundException;
import org.example.turism_app.model.AuditLog;
import org.example.turism_app.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/** Лаба №10: збереження і читання журналу аудиту. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);
    private static final int MAX_LIMIT = 200;

    private final AuditLogRepository auditLogRepository;

    /** Зберігає запис. Помилка запису аудиту не повинна ламати сам запит користувача. */
    @Transactional
    public void record(String username, String method, String path, int status, String authType, long durationMs) {
        try {
            AuditLog entry = new AuditLog();
            entry.setUsername(username);
            entry.setMethod(method);
            entry.setPath(path.length() > 500 ? path.substring(0, 500) : path);
            entry.setStatus(status);
            entry.setAuthType(authType);
            entry.setDurationMs(durationMs);
            entry.setCreatedAt(LocalDateTime.now());
            auditLogRepository.save(entry);
        } catch (RuntimeException e) {
            log.warn("Не вдалося зберегти запис аудиту: {}", e.getMessage());
        }
    }

    public List<AuditLogResponse> search(String username, String method, Integer status, int limit) {
        String normalizedMethod = (method == null || method.isBlank()) ? null : method.toUpperCase(Locale.ROOT);
        String normalizedUser = (username == null || username.isBlank()) ? null : username;
        return auditLogRepository.search(normalizedUser, normalizedMethod, status, page(limit))
                .stream().map(AuditLogResponse::from).toList();
    }

    public AuditLogResponse getById(Long id) {
        return auditLogRepository.findById(id)
                .map(AuditLogResponse::from)
                .orElseThrow(() -> new NotFoundException("Запис аудиту", id));
    }

    public List<AuditLogResponse> getByUser(String username, int limit) {
        return auditLogRepository.findByUsernameOrderByIdDesc(username, page(limit))
                .stream().map(AuditLogResponse::from).toList();
    }

    private static PageRequest page(int limit) {
        return PageRequest.of(0, Math.max(1, Math.min(limit, MAX_LIMIT)));
    }
}
