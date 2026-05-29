package com.todo.application.analytics;

import com.todo.application.security.SecurityUtils;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class AnalyticsService {

    private final AnalyticsRepository analyticsRepository;

    public AnalyticsService(AnalyticsRepository analyticsRepository) {
        this.analyticsRepository = analyticsRepository;
    }

    public AnalyticsResponse getTaskAnalytics() {
        UUID orgId = SecurityUtils.currentUser().getOrganizationId();
        List<OverdueByUser> overdue = analyticsRepository.findOverdueCountsByUser(orgId).stream()
                .map(row -> new OverdueByUser(
                        UUID.fromString(row[0].toString()),
                        row[1].toString(),
                        ((Number) row[2]).longValue()))
                .toList();
        Double avgSeconds = analyticsRepository.findAvgCompletionSeconds(orgId);
        return new AnalyticsResponse(overdue, avgSeconds != null ? avgSeconds : 0.0);
    }

    public record OverdueByUser(UUID userId, String email, long overdueCount) {
    }

    public record AnalyticsResponse(List<OverdueByUser> overdueByUser, double avgCompletionTimeSeconds) {
    }
}
