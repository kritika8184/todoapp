package com.todo.application.service;

import com.todo.application.cache.TaskListCacheService;
import com.todo.application.domain.Priority;
import com.todo.application.domain.Project;
import com.todo.application.domain.Role;
import com.todo.application.domain.Task;
import com.todo.application.domain.TaskStatus;
import com.todo.application.domain.User;
import com.todo.application.repository.TaskRepository;
import com.todo.application.repository.UserRepository;
import com.todo.application.security.SecurityUtils;
import com.todo.application.security.UserPrincipal;
import com.todo.application.web.ApiException;
import com.todo.application.web.ErrorCode;
import com.todo.application.web.dto.CreateTaskRequest;
import com.todo.application.web.dto.StatusTransitionRequest;
import com.todo.application.web.dto.TaskPageResponse;
import com.todo.application.web.dto.TaskResponse;
import com.todo.application.web.dto.UpdateTaskRequest;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final ProjectService projectService;
    private final TaskStatusService taskStatusService;
    private final TaskListCacheService cacheService;

    public TaskService(
            TaskRepository taskRepository,
            UserRepository userRepository,
            ProjectService projectService,
            TaskStatusService taskStatusService,
            TaskListCacheService cacheService) {
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.projectService = projectService;
        this.taskStatusService = taskStatusService;
        this.cacheService = cacheService;
    }

    @Transactional
    public TaskResponse create(UUID projectId, CreateTaskRequest request) {
        Project project = projectService.findInOrg(projectId);
        User assignee = validateAssignee(request.assigneeId(), project.getOrganizationId());

        Task task = new Task();
        task.setProjectId(project.getId());
        task.setOrganizationId(project.getOrganizationId());
        task.setAssigneeId(assignee.getId());
        task.setTitle(request.title());
        task.setDescription(request.description());
        if (request.priority() != null) {
            task.setPriority(request.priority());
        }
        task.setDueDate(request.dueDate());

        Task saved = taskRepository.save(task);
        cacheService.invalidateForAssignee(saved.getAssigneeId());
        return TaskResponse.from(saved);
    }

    public TaskResponse get(UUID id) {
        return TaskResponse.from(findInOrg(id));
    }

    @Transactional
    public TaskResponse update(UUID id, UpdateTaskRequest request) {
        Task task = findInOrg(id);
        UUID previousAssignee = task.getAssigneeId();

        if (request.title() != null) {
            task.setTitle(request.title());
        }
        if (request.description() != null) {
            task.setDescription(request.description());
        }
        if (request.priority() != null) {
            task.setPriority(request.priority());
        }
        if (request.dueDate() != null) {
            task.setDueDate(request.dueDate());
        }
        if (request.assigneeId() != null) {
            User assignee = validateAssignee(request.assigneeId(), task.getOrganizationId());
            task.setAssigneeId(assignee.getId());
        }

        Task saved = taskRepository.save(task);
        cacheService.invalidateForAssignee(previousAssignee);
        if (!previousAssignee.equals(saved.getAssigneeId())) {
            cacheService.invalidateForAssignee(saved.getAssigneeId());
        }
        return TaskResponse.from(saved);
    }

    @Transactional
    public TaskResponse transitionStatus(UUID id, StatusTransitionRequest request) {
        Task task = findInOrg(id);
        taskStatusService.transition(task, request.status());
        Task saved = taskRepository.save(task);
        cacheService.invalidateForAssignee(saved.getAssigneeId());
        return TaskResponse.from(saved);
    }

    @Transactional
    public void delete(UUID id) {
        Task task = findInOrg(id);
        UUID assigneeId = task.getAssigneeId();
        taskRepository.delete(task);
        cacheService.invalidateForAssignee(assigneeId);
    }

    public TaskPageResponse list(int page, int limit, TaskStatus status, Priority priority, UUID assigneeFilter) {
        UserPrincipal principal = SecurityUtils.currentUser();
        UUID assigneeId = resolveAssigneeFilter(principal, assigneeFilter);

        if (assigneeId != null) {
            String cacheKey = cacheService.buildKey(
                    principal.getOrganizationId(), assigneeId, page, limit, status, priority);
            return cacheService.get(cacheKey).orElseGet(() -> {
                TaskPageResponse response = query(page, limit, status, priority, assigneeId, principal);
                cacheService.put(cacheKey, response);
                return response;
            });
        }

        return query(page, limit, status, priority, null, principal);
    }

    private TaskPageResponse query(
            int page, int limit, TaskStatus status, Priority priority, UUID assigneeId, UserPrincipal principal) {
        Page<Task> result = taskRepository.findFiltered(
                principal.getOrganizationId(),
                assigneeId,
                status,
                priority,
                PageRequest.of(page, limit));
        List<TaskResponse> content = result.getContent().stream().map(TaskResponse::from).toList();
        return new TaskPageResponse(
                content, page, limit, result.getTotalElements(), result.getTotalPages());
    }

    private UUID resolveAssigneeFilter(UserPrincipal principal, UUID assigneeFilter) {
        if (principal.getRole() == Role.MEMBER) {
            return principal.getId();
        }
        return assigneeFilter;
    }

    private User validateAssignee(UUID assigneeId, UUID organizationId) {
        return userRepository.findById(assigneeId)
                .filter(u -> u.getOrganizationId().equals(organizationId))
                .orElseThrow(() -> new ApiException(400, ErrorCode.VALIDATION_ERROR, "Assignee must belong to your organization"));
    }

    public Task findInOrg(UUID id) {
        UserPrincipal principal = SecurityUtils.currentUser();
        return taskRepository.findByIdAndOrganizationId(id, principal.getOrganizationId())
                .orElseThrow(() -> new ApiException(404, ErrorCode.NOT_FOUND, "Task not found"));
    }
}
