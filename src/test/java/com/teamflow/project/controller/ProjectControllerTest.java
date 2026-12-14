
package com.teamflow.project.controller;

import com.teamflow.allocation.exception.AllocationConflictException;
import com.teamflow.project.dto.*;
import com.teamflow.project.entity.ProjectStatus;
import com.teamflow.project.service.ProjectService;

import com.teamflow.security.SecurityConfig;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProjectController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "ADMIN")
class ProjectControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

    // 1. CREATE
    @Test
    void createProject_shouldReturn201() throws Exception {

        ProjectResponse response = new ProjectResponse(
                1L,
                "TeamFlow",
                "Internal",
                java.time.LocalDate.of(2026, 11, 10),
                new BigDecimal("250000.00"),
                8,
                ProjectStatus.PLANNED
        );

        when(projectService.createProject(any(ProjectCreateRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(csrf())
                        .content("""
                                {
                                    "projectName": "TeamFlow",
                                    "clientName": "Internal",
                                    "startDate": "2026-11-10",
                                    "budget": 250000.00,
                                    "maxTeamSize": 8,
                                    "status": "PLANNED"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectId").value(1))
                .andExpect(jsonPath("$.projectName").value("TeamFlow"));

        verify(projectService).createProject(any(ProjectCreateRequest.class));
    }

    // 2. GET ALL
    @Test
    void getAllProjects_shouldReturn200() throws Exception {

        ProjectResponse project1 = new ProjectResponse(
                1L, "TeamFlow", "Internal",
                java.time.LocalDate.of(2026, 11, 10),
                new BigDecimal("250000.00"), 8, ProjectStatus.PLANNED
        );

        when(projectService.getAllProjects())
                .thenReturn(List.of(project1));

        mockMvc.perform(get("/api/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].projectName").value("TeamFlow"));
    }

    // 3. GET BY ID - FOUND
    @Test
    void getProjectById_shouldReturn200WhenFound() throws Exception {

        ProjectResponse response = new ProjectResponse(
                1L, "TeamFlow", "Internal",
                java.time.LocalDate.of(2026, 11, 10),
                new BigDecimal("250000.00"), 8, ProjectStatus.PLANNED
        );

        when(projectService.getProjectById(1L))
                .thenReturn(Optional.of(response));

        mockMvc.perform(get("/api/projects/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(1))
                .andExpect(jsonPath("$.projectName").value("TeamFlow"));
    }

    // 4. GET BY ID - NOT FOUND
    @Test
    void getProjectById_shouldReturn404WhenNotFound() throws Exception {

        when(projectService.getProjectById(99L))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/projects/99"))
                .andExpect(status().isNotFound());
    }

    // 5. UPDATE - FOUND
    @Test
    void updateProject_shouldReturn200() throws Exception {

        ProjectResponse response = new ProjectResponse(
                1L, "TeamFlow Enterprise", "Internal",
                java.time.LocalDate.of(2026, 11, 10),
                new BigDecimal("300000.00"), 10, ProjectStatus.ACTIVE
        );

        when(projectService.updateProject(
                eq(1L), any(ProjectUpdateRequest.class)))
                .thenReturn(Optional.of(response));

        mockMvc.perform(put("/api/projects/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "projectName": "TeamFlow Enterprise",
                                    "clientName": "Internal",
                                    "startDate": "2026-11-10",
                                    "budget": 300000.00,
                                    "maxTeamSize": 10,
                                    "status": "ACTIVE"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectName").value("TeamFlow Enterprise"))
                .andExpect(jsonPath("$.maxTeamSize").value(10));
    }

    // 6. UPDATE - NOT FOUND
    @Test
    void updateProject_shouldReturn404WhenNotFound() throws Exception {

        when(projectService.updateProject(
                eq(99L), any(ProjectUpdateRequest.class)))
                .thenReturn(Optional.empty());

        mockMvc.perform(put("/api/projects/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(csrf())
                        .content("""
                                {
                                    "projectName": "TeamFlow",
                                    "clientName": "Internal",
                                    "startDate": "2026-11-10",
                                    "budget": 250000.00,
                                    "maxTeamSize": 8,
                                    "status": "PLANNED"
                                }
                                """))
                .andExpect(status().isNotFound());
    }

    // 7. DELETE - FOUND
    @Test
    void deleteProject_shouldReturn204() throws Exception {

        when(projectService.deleteProjectById(1L))
                .thenReturn(true);

        mockMvc.perform(delete("/api/projects/1")
                .with(csrf()))
                .andExpect(status().isNoContent());

        verify(projectService).deleteProjectById(1L);
    }

    // 8. DELETE - NOT FOUND
    @Test
    void deleteProject_shouldReturn404WhenNotFound() throws Exception {

        when(projectService.deleteProjectById(99L))
                .thenReturn(false);

        mockMvc.perform(delete("/api/projects/99")
                        .with(csrf()))
                .andExpect(status().isNotFound());
    }

   // Assignment succeeds — 204
    @Test
    void assignEmployee_shouldReturn204WhenSuccessful() throws Exception {
        when(projectService.assignEmployeeToProject(1L, 10L))
                .thenReturn(true);

        mockMvc.perform(put("/api/projects/1/employees/10")
                .with(csrf()))
                .andExpect(status().isNoContent());

        verify(projectService).assignEmployeeToProject(1L, 10L);
    }

    // Assignment fails 404
    @Test
    void assignEmployee_shouldReturn404WhenResourceDoesNotExist() throws Exception {
        when(projectService.assignEmployeeToProject(1L, 10L))
                .thenReturn(false);

        mockMvc.perform(put("/api/projects/1/employees/10")
                        .with(csrf()))
                .andExpect(status().isNotFound());
    }

    // Removal succucssed 204
    @Test
    void removeEmployee_shouldReturn204WhenSuccessful() throws Exception {
        when(projectService.removeEmployeeFromProject(1L, 10L))
                .thenReturn(true);

        mockMvc.perform(delete("/api/projects/1/employees/10")
                        .with(csrf()))
                .andExpect(status().isNoContent());

        verify(projectService).removeEmployeeFromProject(1L, 10L);
    }

    // Removal fails 404
    @Test
    void removeEmployee_shouldReturn404WhenResourceDoesNotExist() throws Exception {
        when(projectService.removeEmployeeFromProject(1L, 10L))
                .thenReturn(false);

        mockMvc.perform(delete("/api/projects/1/employees/10")
                        .with(csrf()))
                .andExpect(status().isNotFound());
    }


    @Test
    void assignEmployee_shouldReturn409WhenProjectIsFull()
            throws Exception {

        when(projectService.assignEmployeeToProject(1L, 11L))
                .thenThrow(new AllocationConflictException(
                        "Project has reached its maximum team size of 1"
                ));

        mockMvc.perform(put("/api/projects/1/employees/11")
                .with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Allocation Conflict"))
                .andExpect(jsonPath("$.message")
                        .value("Project has reached its maximum team size of 1"));

        verify(projectService).assignEmployeeToProject(1L, 11L);
    }
}
