package com.todo.application.security;

import com.todo.application.domain.Role;
import com.todo.application.domain.Task;
import com.todo.application.repository.TaskRepository;
import com.todo.application.web.ApiException;
import com.todo.application.web.ErrorCode;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

@Component
public class TaskAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {

    public enum TaskAction {
        READ,
        UPDATE,
        DELETE,
        STATUS_CHANGE
    }

    private final TaskRepository taskRepository;

    public TaskAuthorizationManager(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    @Override
    public AuthorizationDecision check(Supplier<Authentication> authentication, RequestAuthorizationContext context) {
        Authentication auth = authentication.get();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal principal)) {
            return new AuthorizationDecision(false);
        }

        String path = context.getRequest().getRequestURI();
        UUID taskId = extractTaskId(path);
        if (taskId == null) {
            return new AuthorizationDecision(true);
        }

        TaskAction action = resolveAction(context.getRequest().getMethod(), path);
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ApiException(404, ErrorCode.NOT_FOUND, "Task not found"));

        if (!task.getOrganizationId().equals(principal.getOrganizationId())) {
            return new AuthorizationDecision(false);
        }

        boolean allowed = switch (principal.getRole()) {
            case ADMIN -> true;
            case MANAGER -> action != TaskAction.DELETE || true;
            case MEMBER -> isMemberAllowed(principal, task, action);
        };

        if (action == TaskAction.STATUS_CHANGE && principal.getRole() != Role.ADMIN) {
            allowed = allowed && (principal.getRole() == Role.MANAGER
                    || task.getAssigneeId().equals(principal.getId()));
        }

        return new AuthorizationDecision(allowed);
    }

    private boolean isMemberAllowed(UserPrincipal principal, Task task, TaskAction action) {
        if (!task.getAssigneeId().equals(principal.getId())) {
            return false;
        }
        return action == TaskAction.READ || action == TaskAction.UPDATE || action == TaskAction.STATUS_CHANGE;
    }

    private TaskAction resolveAction(String method, String path) {
        if (path.endsWith("/status")) {
            return TaskAction.STATUS_CHANGE;
        }
        return switch (method) {
            case "GET" -> TaskAction.READ;
            case "DELETE" -> TaskAction.DELETE;
            default -> TaskAction.UPDATE;
        };
    }

    private UUID extractTaskId(String path) {
        String prefix = "/api/v1/tasks/";
        if (!path.startsWith(prefix)) {
            return null;
        }
        String remainder = path.substring(prefix.length());
        String idPart = remainder.split("/")[0];
        try {
            return UUID.fromString(idPart);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
