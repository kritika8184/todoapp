package com.todo.application.web;

import com.todo.application.domain.Priority;
import com.todo.application.domain.TaskStatus;
import com.todo.application.service.TaskService;
import com.todo.application.web.dto.CreateTaskRequest;
import com.todo.application.web.dto.StatusTransitionRequest;
import com.todo.application.web.dto.TaskPageResponse;
import com.todo.application.web.dto.TaskResponse;
import com.todo.application.web.dto.UpdateTaskRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping("/projects/{projectId}/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse create(
            @PathVariable UUID projectId, @Valid @RequestBody CreateTaskRequest request) {
        return taskService.create(projectId, request);
    }

    @GetMapping("/tasks")
    public TaskPageResponse list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) UUID assignee) {
        return taskService.list(page, limit, status, priority, assignee);
    }

    @GetMapping("/tasks/{id}")
    public TaskResponse get(@PathVariable UUID id) {
        return taskService.get(id);
    }

    @PatchMapping("/tasks/{id}")
    public TaskResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateTaskRequest request) {
        return taskService.update(id, request);
    }

    @PatchMapping("/tasks/{id}/status")
    public TaskResponse transitionStatus(
            @PathVariable UUID id, @Valid @RequestBody StatusTransitionRequest request) {
        return taskService.transitionStatus(id, request);
    }

    @DeleteMapping("/tasks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        taskService.delete(id);
    }
}
