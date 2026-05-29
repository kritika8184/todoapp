package com.todo.application.web.dto;

import com.todo.application.domain.Priority;
import com.todo.application.web.validation.FutureInstant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

public record CreateTaskRequest(
        @NotBlank(message = "is required") String title,
        String description,
        Priority priority,
        @NotNull(message = "is required") UUID assigneeId,
        @FutureInstant(message = "must be a future date") Instant dueDate) {
}
