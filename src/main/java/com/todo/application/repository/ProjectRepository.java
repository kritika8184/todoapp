package com.todo.application.repository;

import com.todo.application.domain.Project;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectRepository extends JpaRepository<Project, UUID> {

    List<Project> findByOrganizationId(UUID organizationId);

    Optional<Project> findByIdAndOrganizationId(UUID id, UUID organizationId);
}
