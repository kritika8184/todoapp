package com.todo.application.web.dto;

import com.todo.application.domain.Role;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(Role role, @Size(min = 8) String password) {
}
