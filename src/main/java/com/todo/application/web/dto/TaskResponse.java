package com.todo.application.web.dto;

import com.todo.application.domain.Priority;
import com.todo.application.domain.Task;
import com.todo.application.domain.TaskStatus;
import java.time.Instant;
import java.util.UUID;

public record TaskResponse(
        UUID id,
        UUID projectId,
        UUID assigneeId,
        String title,
        String description,
        Priority priority,
        TaskStatus status,
        Instant dueDate,
        Instant completedAt,
        Instant createdAt,
        Instant updatedAt) {

    public static TaskResponse from(Task task) {
        return new TaskResponse(
                task.getId(),
                task.getProjectId(),
                task.getAssigneeId(),
                task.getTitle(),
                task.getDescription(),
                task.getPriority(),
                task.getStatus(),
                task.getDueDate(),
                task.getCompletedAt(),
                task.getCreatedAt(),
                task.getUpdatedAt());
    }
}
