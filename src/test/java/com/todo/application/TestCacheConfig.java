package com.todo.application;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.todo.application.cache.TaskListCacheService;
import com.todo.application.web.dto.TaskPageResponse;
import java.util.Optional;
import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration
public class TestCacheConfig {

    @Bean
    @Primary
    TaskListCacheService taskListCacheService() {
        TaskListCacheService mock = Mockito.mock(TaskListCacheService.class);
        when(mock.get(anyString())).thenReturn(Optional.empty());
        when(mock.buildKey(any(), any(), anyInt(), anyInt(), any(), any())).thenReturn("test-key");
        return mock;
    }
}
