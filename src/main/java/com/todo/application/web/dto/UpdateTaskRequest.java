package com.todo.application.web.dto;

import com.todo.application.domain.Priority;
import com.todo.application.web.validation.FutureInstant;
import java.time.Instant;
import java.util.UUID;

public record UpdateTaskRequest(
        String title,
        String description,
        Priority priority,
        UUID assigneeId,
        @FutureInstant(message = "must be a future date") Instant dueDate) {
}
