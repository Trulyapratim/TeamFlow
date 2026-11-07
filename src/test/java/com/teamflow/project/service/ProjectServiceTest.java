package com.teamflow.project.service;

import com.teamflow.allocation.exception.AllocationConflictException;
import com.teamflow.employee.entity.Employee;
import com.teamflow.employee.repository.EmployeeRepository;
import com.teamflow.project.dto.ProjectCreateRequest;
import com.teamflow.project.dto.ProjectResponse;
import com.teamflow.project.dto.ProjectUpdateRequest;
import com.teamflow.project.entity.Project;
import com.teamflow.project.entity.ProjectStatus;
import com.teamflow.project.repository.ProjectRepository;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProjectServiceTest {

    @Test
    void createProject_shouldSaveProjectAndReturnResponse() {

        // Arrange
        ProjectRepository repository =
                mock(ProjectRepository.class);

        ProjectService service = new ProjectService(
                repository,
                mock(EmployeeRepository.class)
        );

        ProjectCreateRequest request =
                new ProjectCreateRequest(
                        "TeamFlow Platform",
                        "TeamFlow",
                        LocalDate.of(2026, 11, 10),
                        new BigDecimal("250000.00"),
                        8,
                        ProjectStatus.PLANNED
                );

        Project savedProject = new Project(
                "TeamFlow Platform",
                "TeamFlow",
                LocalDate.of(2026, 11, 10),
                new BigDecimal("250000.00"),
                8,
                ProjectStatus.PLANNED
        );

        savedProject.setId(1L);

        when(repository.save(any(Project.class)))
                .thenReturn(savedProject);

        // Act
        ProjectResponse response =
                service.createProject(request);

        // Assert
        assertEquals(1L, response.projectId());
        assertEquals("TeamFlow Platform", response.projectName());
        assertEquals("TeamFlow", response.clientName());
        assertEquals(
                LocalDate.of(2026, 11, 10),
                response.startDate()
        );
        assertEquals(
                new BigDecimal("250000.00"),
                response.budget()
        );
        assertEquals(8, response.maxTeamSize());
        assertEquals(ProjectStatus.PLANNED, response.status());

        verify(repository, times(1))
                .save(any(Project.class));
    }

    @Test
    void getAllProjects_shouldReturnProjectResponses() {

        // Arrange
        ProjectRepository repository = mock(ProjectRepository.class);
        ProjectService service = new ProjectService(
                repository,
                mock(EmployeeRepository.class)
        );

        Project project1 = new Project(
                "TeamFlow",
                "Internal",
                LocalDate.of(2026, 11, 10),
                new BigDecimal("250000.00"),
                8,
                ProjectStatus.PLANNED
        );
        project1.setId(1L);

        Project project2 = new Project(
                "FitPilot",
                "Personal",
                LocalDate.of(2026, 11, 15),
                new BigDecimal("100000.00"),
                5,
                ProjectStatus.ACTIVE
        );
        project2.setId(2L);

        when(repository.findAll())
                .thenReturn(List.of(project1, project2));

        // Act
        List<ProjectResponse> responses = service.getAllProjects();

        // Assert
        assertEquals(2, responses.size());
        assertEquals("TeamFlow", responses.get(0).projectName());
        assertEquals("FitPilot", responses.get(1).projectName());

        verify(repository).findAll();
    }

    @Test
    void getProjectById_shouldReturnProjectWhenFound() {

        // Arrange
        ProjectRepository repository = mock(ProjectRepository.class);
        ProjectService service = new ProjectService(
                repository,
                mock(EmployeeRepository.class)
        );
        Project project = new Project(
                "TeamFlow",
                "Internal",
                LocalDate.of(2026, 11, 10),
                new BigDecimal("250000.00"),
                8,
                ProjectStatus.PLANNED
        );
        project.setId(1L);

        // Read operations continue to use standard findById
        when(repository.findById(1L))
                .thenReturn(Optional.of(project));

        // Act
        Optional<ProjectResponse> result = service.getProjectById(1L);

        // Assert
        assertTrue(result.isPresent());
        assertEquals("TeamFlow", result.get().projectName());
        assertEquals(1L, result.get().projectId());

        verify(repository).findById(1L);
    }

    @Test
    void getProjectById_shouldReturnEmptyWhenNotFound() {

        // Arrange
        ProjectRepository repository = mock(ProjectRepository.class);
        ProjectService service = new ProjectService(
                repository,
                mock(EmployeeRepository.class)
        );

        when(repository.findById(99L))
                .thenReturn(Optional.empty());

        // Act
        Optional<ProjectResponse> result = service.getProjectById(99L);

        // Assert
        assertTrue(result.isEmpty());

        verify(repository).findById(99L);
    }

    @Test
    void updateProject_shouldUpdateProjectWhenFound() {

        // Arrange
        ProjectRepository repository = mock(ProjectRepository.class);
        ProjectService service = new ProjectService(
                repository,
                mock(EmployeeRepository.class)
        );

        Project project = new Project(
                "Old Project",
                "Internal",
                LocalDate.of(2026, 11, 10),
                new BigDecimal("100000.00"),
                5,
                ProjectStatus.PLANNED
        );
        project.setId(1L);

        ProjectUpdateRequest request = new ProjectUpdateRequest(
                "Updated Project",
                "TeamFlow",
                LocalDate.of(2026, 11, 15),
                new BigDecimal("200000.00"),
                10,
                ProjectStatus.ACTIVE
        );

        when(repository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(project));

        when(repository.save(any(Project.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        Optional<ProjectResponse> result =
                service.updateProject(1L, request);

        // Assert
        assertTrue(result.isPresent());
        assertEquals("Updated Project", result.get().projectName());
        assertEquals("TeamFlow", result.get().clientName());
        assertEquals(new BigDecimal("200000.00"), result.get().budget());
        assertEquals(10, result.get().maxTeamSize());
        assertEquals(ProjectStatus.ACTIVE, result.get().status());

        verify(repository).findByIdForUpdate(1L);
        verify(repository).save(any(Project.class));
    }

    @Test
    void updateProject_shouldReturnEmptyWhenNotFound() {

        ProjectRepository repository = mock(ProjectRepository.class);
        ProjectService service = new ProjectService(
                repository,
                mock(EmployeeRepository.class)
        );

        ProjectUpdateRequest request = new ProjectUpdateRequest(
                "Updated Project",
                "TeamFlow",
                LocalDate.of(2026, 11, 15),
                new BigDecimal("200000.00"),
                10,
                ProjectStatus.ACTIVE
        );

        when(repository.findByIdForUpdate(99L))
                .thenReturn(Optional.empty());

        Optional<ProjectResponse> result =
                service.updateProject(99L, request);

        assertTrue(result.isEmpty());

        verify(repository).findByIdForUpdate(99L);
        verify(repository, never()).save(any(Project.class));
    }

    @Test
    void deleteProject_shouldDeleteWhenFound() {

        ProjectRepository repository = mock(ProjectRepository.class);
        ProjectService service = new ProjectService(
                repository,
                mock(EmployeeRepository.class)
        );

        when(repository.existsById(1L)).thenReturn(true);

        boolean result = service.deleteProjectById(1L);

        assertTrue(result);
        verify(repository).deleteById(1L);
    }

    @Test
    void deleteProject_shouldReturnFalseWhenNotFound() {

        ProjectRepository repository = mock(ProjectRepository.class);
        ProjectService service = new ProjectService(
                repository,
                mock(EmployeeRepository.class)
        );

        when(repository.existsById(99L)).thenReturn(false);

        boolean result = service.deleteProjectById(99L);

        assertFalse(result);

        verify(repository, never()).deleteById(99L);
    }



    @Test
    void assignEmployeeToProject_shouldUpdateBothSidesOfRelationship() {
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        EmployeeRepository employeeRepository = mock(EmployeeRepository.class);

        ProjectService service = new ProjectService(
                projectRepository,
                employeeRepository
        );

        Project project = new Project(
                "TeamFlow",
                "Internal",
                LocalDate.now(),
                new BigDecimal("10000.00"),
                5,
                ProjectStatus.PLANNED
        );
        project.setId(1L);

        Employee employee = new Employee(
                "Aman",
                "aman@example.com",
                "Developer",
                new BigDecimal("50000.00")
        );
        employee.setId(10L);

        when(projectRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(project));
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(employee));

        boolean result = service.assignEmployeeToProject(1L, 10L);

        assertTrue(result);
        assertTrue(project.getEmployees().contains(employee));
        assertTrue(employee.getProjects().contains(project));
        assertEquals(1, project.getEmployees().size());
        assertEquals(1, employee.getProjects().size());
    }

    @Test
    void assignEmployeeToProject_shouldNotCreateDuplicateAssignment() {
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        EmployeeRepository employeeRepository = mock(EmployeeRepository.class);

        ProjectService service = new ProjectService(
                projectRepository,
                employeeRepository
        );

        Project project = new Project(
                "TeamFlow",
                "Internal",
                LocalDate.now(),
                new BigDecimal("10000.00"),
                5,
                ProjectStatus.PLANNED
        );
        project.setId(1L);

        Employee employee = new Employee(
                "Aman",
                "aman@example.com",
                "Developer",
                new BigDecimal("50000.00")
        );
        employee.setId(10L);

        when(projectRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(project));
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(employee));

        boolean firstResult = service.assignEmployeeToProject(1L, 10L);
        boolean secondResult = service.assignEmployeeToProject(1L, 10L);

        assertTrue(firstResult);
        assertTrue(secondResult);
        assertEquals(1, project.getEmployees().size());
        assertEquals(1, employee.getProjects().size());
    }

    @Test
    void removeEmployeeFromProject_shouldUpdateBothSidesOfRelationship() {
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        EmployeeRepository employeeRepository = mock(EmployeeRepository.class);

        ProjectService service = new ProjectService(
                projectRepository,
                employeeRepository
        );

        Project project = new Project(
                "TeamFlow",
                "Internal",
                LocalDate.now(),
                new BigDecimal("10000.00"),
                5,
                ProjectStatus.PLANNED
        );
        project.setId(1L);

        Employee employee = new Employee(
                "Aman",
                "aman@example.com",
                "Developer",
                new BigDecimal("50000.00")
        );
        employee.setId(10L);

        project.addEmployee(employee);

        when(projectRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(project));
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(employee));

        boolean result = service.removeEmployeeFromProject(1L, 10L);

        assertTrue(result);
        assertFalse(project.getEmployees().contains(employee));
        assertFalse(employee.getProjects().contains(project));
        assertTrue(project.getEmployees().isEmpty());
        assertTrue(employee.getProjects().isEmpty());
    }


    @Test
    void assignEmployeeToProject_shouldReturnFalseWhenProjectDoesNotExist() {
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        EmployeeRepository employeeRepository = mock(EmployeeRepository.class);

        ProjectService service = new ProjectService(
                projectRepository,
                employeeRepository
        );

        Employee employee = new Employee(
                "Aman",
                "aman@example.com",
                "Developer",
                new BigDecimal("50000.00")
        );

        when(projectRepository.findByIdForUpdate(1L)).thenReturn(Optional.empty());
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(employee));

        boolean result = service.assignEmployeeToProject(1L, 10L);

        assertFalse(result);
    }

    @Test
    void assignEmployeeToProject_shouldReturnFalseWhenEmployeeDoesNotExist() {
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        EmployeeRepository employeeRepository = mock(EmployeeRepository.class);

        ProjectService service = new ProjectService(
                projectRepository,
                employeeRepository
        );

        Project project = new Project(
                "TeamFlow",
                "Internal",
                LocalDate.now(),
                new BigDecimal("10000.00"),
                5,
                ProjectStatus.PLANNED
        );

        when(projectRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(project));
        when(employeeRepository.findById(10L)).thenReturn(Optional.empty());

        boolean result = service.assignEmployeeToProject(1L, 10L);

        assertFalse(result);
        assertTrue(project.getEmployees().isEmpty());
    }

    @Test
    void assignEmployeeToProject_shouldRejectWhenProjectIsFull() {

        // Arrange
        ProjectRepository projectRepository =
                mock(ProjectRepository.class);

        EmployeeRepository employeeRepository =
                mock(EmployeeRepository.class);

        ProjectService service = new ProjectService(
                projectRepository,
                employeeRepository
        );

        Project project = new Project(
                "TeamFlow",
                "Internal",
                LocalDate.now(),
                new BigDecimal("10000.00"),
                1,
                ProjectStatus.PLANNED
        );
        project.setId(1L);

        Employee existingEmployee = new Employee(
                "Existing Employee",
                "existing@example.com",
                "Developer",
                new BigDecimal("50000.00")
        );
        existingEmployee.setId(10L);

        Employee newEmployee = new Employee(
                "New Employee",
                "new@example.com",
                "Developer",
                new BigDecimal("50000.00")
        );
        newEmployee.setId(11L);

        // Fill the project to capacity
        project.addEmployee(existingEmployee);

        when(projectRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(project));

        when(employeeRepository.findById(11L))
                .thenReturn(Optional.of(newEmployee));

        // Act + Assert
        assertThrows(
                AllocationConflictException.class,
                () -> service.assignEmployeeToProject(1L, 11L)
        );

        // Existing assignment must remain unchanged
        assertEquals(1, project.getEmployees().size());

        assertFalse(
                project.getEmployees().contains(newEmployee)
        );

        assertFalse(
                newEmployee.getProjects().contains(project)
        );
    }


    @Test
    void assignEmployeeToProject_shouldRejectWhenProjectIsCompleted() {

        // Arrange
        ProjectRepository projectRepository =
                mock(ProjectRepository.class);

        EmployeeRepository employeeRepository =
                mock(EmployeeRepository.class);

        ProjectService service = new ProjectService(
                projectRepository,
                employeeRepository
        );

        Project project = new Project(
                "Completed Project",
                "TeamFlow",
                LocalDate.now(),
                new BigDecimal("10000.00"),
                5,
                ProjectStatus.COMPLETED
        );

        project.setId(1L);

        Employee employee = new Employee(
                "New Employee",
                "new@example.com",
                "Developer",
                new BigDecimal("50000.00")
        );

        employee.setId(11L);

        when(projectRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(project));

        when(employeeRepository.findById(11L))
                .thenReturn(Optional.of(employee));

        // Act + Assert
        assertThrows(
                AllocationConflictException.class,
                () -> service.assignEmployeeToProject(1L, 11L)
        );

        // No relationship should be created
        assertTrue(project.getEmployees().isEmpty());
        assertTrue(employee.getProjects().isEmpty());
    }

    @Test
    void updateProject_shouldRejectCapacityBelowCurrentTeamSize() {

        // Arrange
        ProjectRepository repository = mock(ProjectRepository.class);

        ProjectService service = new ProjectService(
                repository,
                mock(EmployeeRepository.class)
        );

        Project project = new Project(
                "Current Project",
                "TeamFlow",
                LocalDate.of(2026, 11, 10),
                new BigDecimal("100000.00"),
                5,
                ProjectStatus.ACTIVE
        );

        project.setId(1L);

        // Three employees are already assigned
        Employee employee1 = new Employee(
                "Employee 1", "e1@example.com",
                "Developer", new BigDecimal("50000.00")
        );

        Employee employee2 = new Employee(
                "Employee 2", "e2@example.com",
                "Developer", new BigDecimal("50000.00")
        );

        Employee employee3 = new Employee(
                "Employee 3", "e3@example.com",
                "Developer", new BigDecimal("50000.00")
        );

        project.addEmployee(employee1);
        project.addEmployee(employee2);
        project.addEmployee(employee3);

        ProjectUpdateRequest request = new ProjectUpdateRequest(
                "Updated Project",
                "TeamFlow",
                LocalDate.of(2026, 11, 15),
                new BigDecimal("200000.00"),
                2, // Below current team size of 3
                ProjectStatus.ACTIVE
        );

        when(repository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(project));

        // Act + Assert
        assertThrows(
                AllocationConflictException.class,
                () -> service.updateProject(1L, request)
        );

        // Original state must remain unchanged
        assertEquals(5, project.getMaxTeamSize());
        assertEquals(3, project.getEmployees().size());

        verify(repository, never()).save(any(Project.class));
    }


    @Test
    void updateProject_shouldAllowCapacityEqualToCurrentTeamSize() {

        ProjectRepository repository = mock(ProjectRepository.class);

        ProjectService service = new ProjectService(
                repository,
                mock(EmployeeRepository.class)
        );

        Project project = new Project(
                "TeamFlow",
                "Internal",
                LocalDate.now(),
                new BigDecimal("100000.00"),
                5,
                ProjectStatus.ACTIVE
        );

        project.setId(1L);

        // Current team size = 3
        for (int i = 1; i <= 3; i++) {
            Employee employee = new Employee(
                    "Employee " + i,
                    "employee" + i + "@example.com",
                    "Developer",
                    new BigDecimal("50000.00")
            );
            project.addEmployee(employee);
        }

        // New capacity = exactly 3
        ProjectUpdateRequest request = new ProjectUpdateRequest(
                "TeamFlow Updated",
                "Internal",
                LocalDate.now(),
                new BigDecimal("150000.00"),
                3,
                ProjectStatus.ACTIVE
        );

        when(repository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(project));

        when(repository.save(any(Project.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Optional<ProjectResponse> result =
                service.updateProject(1L, request);

        assertTrue(result.isPresent());
        assertEquals(3, result.get().maxTeamSize());
        assertEquals(3, project.getEmployees().size());

        verify(repository).save(project);
    }
}