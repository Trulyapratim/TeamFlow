package com.teamflow.project.service;

//
//ProjectController
//       ↓
//ProjectService
//       ↓
//Convert Request DTO → Project Entity
//       ↓
//               ProjectRepository.save()
//       ↓
//PostgreSQL
//       ↓
//Convert Saved Entity → Response DTO

import com.teamflow.project.dto.ProjectCreateRequest;
import com.teamflow.project.dto.ProjectResponse;
import com.teamflow.project.dto.ProjectUpdateRequest;
import com.teamflow.project.entity.Project;
import com.teamflow.project.repository.ProjectRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;

    public ProjectService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    // Create project
    public ProjectResponse createProject(ProjectCreateRequest request) {

        Project project = new Project(
                request.projectName(),
                request.clientName(),
                request.startDate(),
                request.budget(),
                request.maxTeamSize(),
                request.status()
        );

        Project savedProject = projectRepository.save(project);

        return toResponse(savedProject);
    }

    // Get all projects
    public List<ProjectResponse> getAllProjects() {

        return projectRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Get project by ID
    public Optional<ProjectResponse> getProjectById(Long id) {

        return projectRepository.findById(id)
                .map(this::toResponse);
    }

    // Update project
    public Optional<ProjectResponse> updateProject(
            Long id,
            ProjectUpdateRequest request
    ) {

        return projectRepository.findById(id)
                .map(existingProject -> {

                    existingProject.setProjectName(request.projectName());
                    existingProject.setClientName(request.clientName());
                    existingProject.setStartDate(request.startDate());
                    existingProject.setBudget(request.budget());
                    existingProject.setMaxTeamSize(request.maxTeamSize());
                    existingProject.setStatus(request.status());

                    Project savedProject =
                            projectRepository.save(existingProject);

                    return toResponse(savedProject);
                });
    }

    // Delete project
    public boolean deleteProjectById(Long id) {

        if (!projectRepository.existsById(id)) {
            return false;
        }

        projectRepository.deleteById(id);
        return true;
    }

    // Convert Entity into Response DTO
    private ProjectResponse toResponse(Project project) {

        return new ProjectResponse(
                project.getId(),
                project.getProjectName(),
                project.getClientName(),
                project.getStartDate(),
                project.getBudget(),
                project.getMaxTeamSize(),
                project.getStatus()
        );
    }
}
