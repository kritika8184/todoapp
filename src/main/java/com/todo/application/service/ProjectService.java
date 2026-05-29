package com.todo.application.service;

import com.todo.application.domain.Project;
import com.todo.application.repository.ProjectRepository;
import com.todo.application.security.SecurityUtils;
import com.todo.application.security.UserPrincipal;
import com.todo.application.web.ApiException;
import com.todo.application.web.ErrorCode;
import com.todo.application.web.dto.ProjectRequest;
import com.todo.application.web.dto.ProjectResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;

    public ProjectService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    @Transactional
    public ProjectResponse create(ProjectRequest request) {
        UserPrincipal principal = SecurityUtils.currentUser();
        Project project = new Project();
        project.setOrganizationId(principal.getOrganizationId());
        project.setName(request.name());
        return ProjectResponse.from(projectRepository.save(project));
    }

    public List<ProjectResponse> list() {
        UUID orgId = SecurityUtils.currentUser().getOrganizationId();
        return projectRepository.findByOrganizationId(orgId).stream()
                .map(ProjectResponse::from)
                .toList();
    }

    public ProjectResponse get(UUID id) {
        return ProjectResponse.from(findInOrg(id));
    }

    @Transactional
    public ProjectResponse update(UUID id, ProjectRequest request) {
        Project project = findInOrg(id);
        project.setName(request.name());
        return ProjectResponse.from(projectRepository.save(project));
    }

    @Transactional
    public void delete(UUID id) {
        projectRepository.delete(findInOrg(id));
    }

    public Project findInOrg(UUID id) {
        UserPrincipal principal = SecurityUtils.currentUser();
        return projectRepository.findByIdAndOrganizationId(id, principal.getOrganizationId())
                .orElseThrow(() -> new ApiException(404, ErrorCode.NOT_FOUND, "Project not found"));
    }
}
