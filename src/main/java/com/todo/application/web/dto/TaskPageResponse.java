package com.todo.application.web.dto;

import java.util.List;

public record TaskPageResponse(List<TaskResponse> content, int page, int limit, long totalElements, int totalPages) {
}
