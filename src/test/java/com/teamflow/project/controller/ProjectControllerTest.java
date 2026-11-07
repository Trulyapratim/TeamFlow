
package com.teamflow.project.controller;

import com.teamflow.project.dto.*;
import com.teamflow.project.entity.ProjectStatus;
import com.teamflow.project.service.ProjectService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProjectController.class)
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

        mockMvc.perform(delete("/api/projects/1"))
                .andExpect(status().isNoContent());

        verify(projectService).deleteProjectById(1L);
    }

    // 8. DELETE - NOT FOUND
    @Test
    void deleteProject_shouldReturn404WhenNotFound() throws Exception {

        when(projectService.deleteProjectById(99L))
                .thenReturn(false);

        mockMvc.perform(delete("/api/projects/99"))
                .andExpect(status().isNotFound());
    }
}
