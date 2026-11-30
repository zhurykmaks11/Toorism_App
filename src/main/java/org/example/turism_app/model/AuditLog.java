package org.example.turism_app.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Лаба №10: один запис журналу аудиту = один запит до API. */
@Entity
@Table(name = "audit_log")
@Getter
@Setter
@NoArgsConstructor
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Хто виконав запит (логін з JWT / Basic Auth або anonymous). */
    @Column(nullable = false, length = 50)
    private String username;

    @Column(nullable = false, length = 10)
    private String method;

    @Column(nullable = false, length = 500)
    private String path;

    /** HTTP-код відповіді: 200, 201, 403 ... */
    @Column(nullable = false)
    private Integer status;

    /** Спосіб входу: JWT, BASIC або NONE. */
    @Column(name = "auth_type", nullable = false, length = 10)
    private String authType;

    @Column(name = "duration_ms", nullable = false)
    private Long durationMs;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}
