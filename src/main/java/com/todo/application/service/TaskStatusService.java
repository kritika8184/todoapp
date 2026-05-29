package com.todo.application.service;

import com.todo.application.domain.Task;
import com.todo.application.domain.TaskStatus;
import com.todo.application.notification.TaskNotificationService;
import com.todo.application.web.ApiException;
import com.todo.application.web.ErrorCode;
import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class TaskStatusService {

    private static final Map<TaskStatus, Set<TaskStatus>> TRANSITIONS = new EnumMap<>(TaskStatus.class);

    static {
        TRANSITIONS.put(TaskStatus.TODO, EnumSet.of(TaskStatus.IN_PROGRESS, TaskStatus.BLOCKED));
        TRANSITIONS.put(TaskStatus.IN_PROGRESS, EnumSet.of(TaskStatus.IN_REVIEW, TaskStatus.BLOCKED));
        TRANSITIONS.put(TaskStatus.IN_REVIEW, EnumSet.of(TaskStatus.DONE, TaskStatus.BLOCKED));
        TRANSITIONS.put(TaskStatus.BLOCKED, EnumSet.of(TaskStatus.TODO));
        TRANSITIONS.put(TaskStatus.DONE, EnumSet.noneOf(TaskStatus.class));
    }

    private final TaskNotificationService notificationService;

    public TaskStatusService(TaskNotificationService notificationService) {
        this.notificationService = notificationService;
    }

    public Task transition(Task task, TaskStatus newStatus) {
        TaskStatus current = task.getStatus();
        if (current == newStatus) {
            return task;
        }
        Set<TaskStatus> allowed = TRANSITIONS.getOrDefault(current, EnumSet.noneOf(TaskStatus.class));
        if (!allowed.contains(newStatus)) {
            throw new ApiException(
                    409,
                    ErrorCode.INVALID_STATUS_TRANSITION,
                    "Cannot transition from " + current + " to " + newStatus);
        }
        task.setStatus(newStatus);
        if (newStatus == TaskStatus.DONE) {
            task.setCompletedAt(Instant.now());
        } else if (current == TaskStatus.DONE) {
            task.setCompletedAt(null);
        }
        notificationService.notifyStatusChange(task, current, newStatus);
        return task;
    }
}
