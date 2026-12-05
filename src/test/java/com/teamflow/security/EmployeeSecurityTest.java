
package com.teamflow.security;

import com.teamflow.employee.controller.EmployeeController;
import com.teamflow.employee.service.EmployeeService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.verify;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EmployeeController.class)
@Import(SecurityConfig.class)
class EmployeeSecurityTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    EmployeeService employeeService;

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void employeeCannotAccessEmployeeManagement() throws Exception {

        when(employeeService.getAllEmployees())
                .thenReturn(List.of());

        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isForbidden());
        // 403
    }


    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanAccessEmployeeManagement() throws Exception {

        when(employeeService.getAllEmployees())
                .thenReturn(List.of());

        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isOk());
        // 200 ok

        // verify(...) — ADMIN की allowed request वास्तव में service तक पहुँची।
        verify(employeeService).getAllEmployees();
    }

}
