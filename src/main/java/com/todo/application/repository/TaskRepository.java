package com.todo.application.repository;

import com.todo.application.domain.Priority;
import com.todo.application.domain.Task;
import com.todo.application.domain.TaskStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskRepository extends JpaRepository<Task, UUID> {

    Optional<Task> findByIdAndOrganizationId(UUID id, UUID organizationId);

    @Query("""
            SELECT t FROM Task t
            WHERE t.organizationId = :orgId
            AND (:assigneeId IS NULL OR t.assigneeId = :assigneeId)
            AND (:status IS NULL OR t.status = :status)
            AND (:priority IS NULL OR t.priority = :priority)
            """)
    Page<Task> findFiltered(
            @Param("orgId") UUID organizationId,
            @Param("assigneeId") UUID assigneeId,
            @Param("status") TaskStatus status,
            @Param("priority") Priority priority,
            Pageable pageable);
}
