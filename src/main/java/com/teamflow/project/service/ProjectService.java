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

import com.teamflow.allocation.exception.AllocationConflictException;
import com.teamflow.employee.entity.Employee;
import com.teamflow.employee.repository.EmployeeRepository;
import com.teamflow.project.dto.ProjectCreateRequest;
import com.teamflow.project.dto.ProjectResponse;
import com.teamflow.project.dto.ProjectUpdateRequest;
import com.teamflow.project.entity.Project;
import com.teamflow.project.entity.ProjectStatus;
import com.teamflow.project.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final EmployeeRepository employeeRepository;

    public ProjectService(ProjectRepository projectRepository, EmployeeRepository employeeRepository) {
        this.projectRepository = projectRepository;
        this.employeeRepository = employeeRepository;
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
    @Transactional
    public Optional<ProjectResponse> updateProject(
            Long id,
            ProjectUpdateRequest request
    ) {

        return projectRepository.findByIdForUpdate(id)
                .map(existingProject -> {

                    int currentTeamSize =
                            existingProject.getEmployees().size();

                    // Validate capacity before modifying the project
                    if (request.maxTeamSize() < currentTeamSize) {
                        throw new AllocationConflictException(
                                "Maximum team size cannot be lower than "
                                        + "the current number of assigned employees."
                        );
                    }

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


    @Transactional
    public boolean assignEmployeeToProject(Long projectId, Long employeeId) {
        var projectOptional = projectRepository.findByIdForUpdate(projectId);
        var employeeOptional = employeeRepository.findById(employeeId);

        if (projectOptional.isEmpty() || employeeOptional.isEmpty()) {
            return false;
        }

        Project project = projectOptional.get();
        Employee employee = employeeOptional.get();

        boolean alreadyAssigned = project.getEmployees().stream()
                .anyMatch(existing -> employeeId.equals(existing.getId()));

// Preserve idempotent assignment behaviour
        if (alreadyAssigned) {
            return true;
        }

// Reject new assignments to completed projects
        if (project.getStatus() == ProjectStatus.COMPLETED) {
            throw new AllocationConflictException(
                    "Cannot assign employees to a completed project."
            );
        }

// Check project capacity
        int currentTeamSize = project.getEmployees().size();

        if (currentTeamSize >= project.getMaxTeamSize()) {
            throw new AllocationConflictException(
                    "Project has reached its maximum team size of "
                            + project.getMaxTeamSize()
            );
        }

        project.addEmployee(employee);

        return true;
    }

    @Transactional
    public boolean removeEmployeeFromProject(Long projectId, Long employeeId) {

        var projectOptional =
                projectRepository.findByIdForUpdate(projectId);

        var employeeOptional =
                employeeRepository.findById(employeeId);

        if (projectOptional.isEmpty() || employeeOptional.isEmpty()) {
            return false;
        }

        Project project = projectOptional.get();

        Employee assignedEmployee = project.getEmployees().stream()
                .filter(existing -> employeeId.equals(existing.getId()))
                .findFirst()
                .orElse(null);

        if (assignedEmployee != null) {
            project.removeEmployee(assignedEmployee);
        }

        return true;
    }


}
