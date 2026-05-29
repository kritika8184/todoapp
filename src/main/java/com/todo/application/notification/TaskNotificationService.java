package com.todo.application.notification;

import com.todo.application.domain.Task;
import com.todo.application.domain.TaskStatus;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Service
public class TaskNotificationService {

    private final Map<UUID, SseEmitter> emitters = new ConcurrentHashMap<>();

    public SseEmitter subscribe(UUID userId) {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.put(userId, emitter);
        emitter.onCompletion(() -> emitters.remove(userId));
        emitter.onTimeout(() -> emitters.remove(userId));
        emitter.onError(e -> emitters.remove(userId));
        return emitter;
    }

    public void notifyStatusChange(Task task, TaskStatus oldStatus, TaskStatus newStatus) {
        SseEmitter emitter = emitters.get(task.getAssigneeId());
        if (emitter == null) {
            return;
        }
        try {
            emitter.send(SseEmitter.event()
                    .name("task-status-changed")
                    .data(Map.of(
                            "taskId", task.getId().toString(),
                            "oldStatus", oldStatus.name(),
                            "newStatus", newStatus.name())));
        } catch (IOException e) {
            emitters.remove(task.getAssigneeId());
        }
    }
}
