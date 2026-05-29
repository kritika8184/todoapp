package com.todo.application.analytics;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class AnalyticsRepository {

    private final EntityManager entityManager;

    public AnalyticsRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @SuppressWarnings("unchecked")
    public List<Object[]> findOverdueCountsByUser(UUID organizationId) {
        Query query = entityManager.createNativeQuery("""
                SELECT u.id, u.email, COUNT(t.id) AS overdue_count
                FROM users u
                LEFT JOIN tasks t ON t.assignee_id = u.id
                    AND t.organization_id = :orgId
                    AND t.status <> 'DONE'
                    AND t.due_date < NOW()
                WHERE u.organization_id = :orgId
                GROUP BY u.id, u.email
                ORDER BY overdue_count DESC
                """);
        query.setParameter("orgId", organizationId);
        return query.getResultList();
    }

    public Double findAvgCompletionSeconds(UUID organizationId) {
        Query query = entityManager.createNativeQuery("""
                SELECT AVG(EXTRACT(EPOCH FROM (completed_at - created_at)))
                FROM tasks
                WHERE organization_id = :orgId AND status = 'DONE' AND completed_at IS NOT NULL
                """);
        query.setParameter("orgId", organizationId);
        Object result = query.getSingleResult();
        return result != null ? ((Number) result).doubleValue() : 0.0;
    }
}
