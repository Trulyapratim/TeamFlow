
package com.teamflow.project.service;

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

        ProjectService service =
                new ProjectService(repository);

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
        ProjectService service = new ProjectService(repository);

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
        ProjectService service = new ProjectService(repository);

        Project project = new Project(
                "TeamFlow",
                "Internal",
                LocalDate.of(2026, 11, 10),
                new BigDecimal("250000.00"),
                8,
                ProjectStatus.PLANNED
        );
        project.setId(1L);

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
        ProjectService service = new ProjectService(repository);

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
        ProjectService service = new ProjectService(repository);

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

        when(repository.findById(1L))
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

        verify(repository).findById(1L);
        verify(repository).save(any(Project.class));
    }
    @Test
    void updateProject_shouldReturnEmptyWhenNotFound() {

        ProjectRepository repository = mock(ProjectRepository.class);
        ProjectService service = new ProjectService(repository);

        ProjectUpdateRequest request = new ProjectUpdateRequest(
                "Updated Project",
                "TeamFlow",
                LocalDate.of(2026, 11, 15),
                new BigDecimal("200000.00"),
                10,
                ProjectStatus.ACTIVE
        );

        when(repository.findById(99L))
                .thenReturn(Optional.empty());

        Optional<ProjectResponse> result =
                service.updateProject(99L, request);

        assertTrue(result.isEmpty());

        verify(repository).findById(99L);
        verify(repository, never()).save(any(Project.class));
    }

    @Test
    void deleteProject_shouldDeleteWhenFound() {

        ProjectRepository repository = mock(ProjectRepository.class);
        ProjectService service = new ProjectService(repository);

        when(repository.existsById(1L)).thenReturn(true);

        boolean result = service.deleteProjectById(1L);

        assertTrue(result);
        verify(repository).deleteById(1L);
    }

    @Test
    void deleteProject_shouldReturnFalseWhenNotFound() {

        ProjectRepository repository = mock(ProjectRepository.class);
        ProjectService service = new ProjectService(repository);

        when(repository.existsById(99L)).thenReturn(false);

        boolean result = service.deleteProjectById(99L);

        assertFalse(result);

        verify(repository, never()).deleteById(99L);
    }
}
