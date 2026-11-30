package org.example.turism_app.repository;

import org.example.turism_app.model.AuditLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    /** Записи аудиту з необов'язковими фільтрами, новіші першими. */
    @Query("""
            select a from AuditLog a
            where (:username is null or a.username = :username)
              and (:method is null or a.method = :method)
              and (:status is null or a.status = :status)
            order by a.id desc
            """)
    List<AuditLog> search(@Param("username") String username,
                          @Param("method") String method,
                          @Param("status") Integer status,
                          Pageable pageable);

    List<AuditLog> findByUsernameOrderByIdDesc(String username, Pageable pageable);
}
