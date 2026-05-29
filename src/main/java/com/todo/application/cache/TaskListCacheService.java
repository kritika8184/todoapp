package com.todo.application.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.todo.application.config.CacheProperties;
import com.todo.application.domain.Priority;
import com.todo.application.domain.TaskStatus;
import com.todo.application.web.dto.TaskPageResponse;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.stereotype.Service;

@Service
@org.springframework.context.annotation.Profile("!test")
public class TaskListCacheService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final Duration ttl;

    public TaskListCacheService(
            StringRedisTemplate redisTemplate, ObjectMapper objectMapper, CacheProperties cacheProperties) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.ttl = Duration.ofMinutes(cacheProperties.taskListTtlMinutes());
    }

    public String buildKey(
            UUID orgId,
            UUID assigneeId,
            int page,
            int limit,
            TaskStatus status,
            Priority priority) {
        return "tasks:list:org:" + orgId + ":assignee:" + assigneeId + ":p:" + page + ":l:" + limit + ":st:"
                + (status != null ? status.name() : "ALL") + ":pr:"
                + (priority != null ? priority.name() : "ALL");
    }

    public Optional<TaskPageResponse> get(String key) {
        String json = redisTemplate.opsForValue().get(key);
        if (json == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(json, TaskPageResponse.class));
        } catch (JsonProcessingException e) {
            redisTemplate.delete(key);
            return Optional.empty();
        }
    }

    public void put(String key, TaskPageResponse page) {
        try {
            redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(page), ttl);
        } catch (JsonProcessingException ignored) {
        }
    }

    public void invalidateForAssignee(UUID assigneeId) {
        String pattern = "tasks:list:*:assignee:" + assigneeId + ":*";
        ScanOptions options = ScanOptions.scanOptions().match(pattern).count(100).build();
        try (Cursor<String> cursor = redisTemplate.scan(options)) {
            while (cursor.hasNext()) {
                redisTemplate.delete(cursor.next());
            }
        }
    }
}
