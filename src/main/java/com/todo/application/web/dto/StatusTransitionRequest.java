package com.todo.application.web.dto;

import com.todo.application.domain.TaskStatus;
import jakarta.validation.constraints.NotNull;

public record StatusTransitionRequest(@NotNull(message = "is required") TaskStatus status) {
}
