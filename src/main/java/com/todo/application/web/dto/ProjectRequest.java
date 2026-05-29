package com.todo.application.web.dto;

import jakarta.validation.constraints.NotBlank;

public record ProjectRequest(@NotBlank(message = "is required") String name) {
}
