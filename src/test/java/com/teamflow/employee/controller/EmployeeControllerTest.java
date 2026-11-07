package com.teamflow.employee.controller;

import com.teamflow.employee.dto.EmployeeUpdateRequest;
import com.teamflow.employee.service.EmployeeService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.teamflow.employee.dto.EmployeeCreateRequest;
import com.teamflow.employee.dto.EmployeeResponse;

import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;


//Annotation	Purpose
//@WebMvcTest	Loads the Spring MVC testing environment for the selected controller.
//@MockitoBean	Adds a Mockito mock into the Spring test context to replace the real service bean.


//There are four new concepts worth remembering:
//
//        mockMvc.perform()
//
//Simulates sending an HTTP request.
//
//contentType()
//
//Specifies that we're sending JSON.
//
//andExpect(status().isCreated())
//
//Checks whether our controller returns HTTP 201.
//
//jsonPath("$.name").value("Aman")
//
//Checks the name property in the JSON response.
//
//The $ represents the root of the JSON document.

@WebMvcTest(EmployeeController.class)
class EmployeeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EmployeeService employeeService;

    @Test
    void createEmployee_shouldReturn201() throws Exception {

        // Arrange
        EmployeeResponse response = new EmployeeResponse(
                1L,
                "Aman",
                "aman@example.com",
                "Developer",
                new BigDecimal("50000.00")
        );

        when(employeeService.createEmployee(any(EmployeeCreateRequest.class)))
                .thenReturn(response);

        // Act + Assert
        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "Aman",
                                "email": "aman@example.com",
                                "designation": "Developer",
                                "salary": 50000.00
                            }
                            """))

                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Aman"))
                .andExpect(jsonPath("$.email").value("aman@example.com"))
                .andExpect(jsonPath("$.designation").value("Developer"));

        verify(employeeService, times(1))
                .createEmployee(any(EmployeeCreateRequest.class));
    }


    @Test
    void getAllEmployees_shouldReturn200() throws Exception {

        // Arrange
        EmployeeResponse employee1 = new EmployeeResponse(
                1L, "Aman", "aman@example.com",
                "Developer", new BigDecimal("50000.00")
        );

        EmployeeResponse employee2 = new EmployeeResponse(
                2L, "Rahul", "rahul@example.com",
                "Tester", new BigDecimal("30000.00")
        );

        when(employeeService.getAllEmployees())
                .thenReturn(List.of(employee1, employee2));

        // Act + Assert
        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Aman"))
                .andExpect(jsonPath("$[1].name").value("Rahul"));
    }


    @Test
    void getEmployeeById_shouldReturn200WhenFound() throws Exception {

        // Arrange
        EmployeeResponse employee = new EmployeeResponse(
                1L, "Aman", "aman@example.com",
                "Developer", new BigDecimal("50000.00")
        );

        when(employeeService.getEmployeeById(1L))
                .thenReturn(Optional.of(employee));

        // Act + Assert
        mockMvc.perform(get("/api/employees/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Aman"));
    }


    @Test
    void getEmployeeById_shouldReturn404WhenNotFound() throws Exception {

        when(employeeService.getEmployeeById(99L))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/employees/99"))
                .andExpect(status().isNotFound());
    }


    @Test
    void updateEmployee_shouldReturn200() throws Exception {

        EmployeeResponse response = new EmployeeResponse(
                1L, "Aman Sharma", "aman@example.com",
                "Senior Developer", new BigDecimal("70000.00")
        );

        when(employeeService.updateEmployee(
                eq(1L), any(EmployeeUpdateRequest.class)))
                .thenReturn(Optional.of(response));

        mockMvc.perform(put("/api/employees/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "Aman Sharma",
                                "email": "aman@example.com",
                                "designation": "Senior Developer",
                                "salary": 70000.00
                            }
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Aman Sharma"))
                .andExpect(jsonPath("$.designation").value("Senior Developer"));
    }


    @Test
    void deleteEmployee_shouldReturn204() throws Exception {

        when(employeeService.deleteEmployeeById(1L))
                .thenReturn(true);

        mockMvc.perform(delete("/api/employees/1"))
                .andExpect(status().isNoContent());

        verify(employeeService).deleteEmployeeById(1L);
    }


    @Test
    void deleteEmployee_shouldReturn404WhenNotFound() throws Exception {

        when(employeeService.deleteEmployeeById(99L))
                .thenReturn(false);

        mockMvc.perform(delete("/api/employees/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void createEmployee_shouldReturn400ForInvalidRequest() throws Exception {

        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "",
                                "email": "invalid-email",
                                "designation": "",
                                "salary": -100
                            }
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Validation Failed"));

        verify(employeeService, never())
                .createEmployee(any(EmployeeCreateRequest.class));
    }


}