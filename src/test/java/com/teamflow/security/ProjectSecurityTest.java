
package com.teamflow.security;

import com.teamflow.project.controller.ProjectController;
import com.teamflow.project.service.ProjectService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProjectController.class)
@Import(SecurityConfig.class)
class ProjectSecurityTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    ProjectService projectService;

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void employeeCannotAccessProjectManagement() throws Exception {

        mockMvc.perform(get("/api/projects"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(projectService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanAccessProjectManagement() throws Exception {

        when(projectService.getAllProjects())
                .thenReturn(List.of());

        mockMvc.perform(get("/api/projects"))
                .andExpect(status().isOk());

        verify(projectService).getAllProjects();
    }
}
