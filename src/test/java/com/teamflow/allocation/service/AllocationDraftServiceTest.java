
package com.teamflow.allocation.service;

import com.teamflow.allocation.dto.AllocationDraftRequest;
import com.teamflow.employee.repository.EmployeeRepository;
import com.teamflow.project.repository.ProjectRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AllocationDraftServiceTest {

    private EmployeeRepository employeeRepository;
    private ProjectRepository projectRepository;
    private AllocationDraftService service;

    @BeforeEach
    void setUp() {
        employeeRepository = mock(EmployeeRepository.class);
        projectRepository = mock(ProjectRepository.class);

        service = new AllocationDraftService(
                employeeRepository,
                projectRepository
        );
    }

    // TEST 1: Employee does not exist
    @Test
    void shouldRejectDraftWhenEmployeeDoesNotExist() {

        // ARRANGE
        AllocationDraftRequest request =
                new AllocationDraftRequest(
                        999L,
                        List.of(3L, 5L, 8L)
                );

        when(employeeRepository.existsById(999L))
                .thenReturn(false);

        // ACT + ASSERT
        assertThrows(
                NoSuchElementException.class,
                () -> service.validateReferences(request)
        );

        verify(employeeRepository).existsById(999L);

        // If employee doesn't exist, projects should not be checked
        verifyNoInteractions(projectRepository);
    }

    // TEST 2: Employee exists, but one project does not
    @Test
    void shouldRejectDraftWhenProjectDoesNotExist() {

        // ARRANGE
        AllocationDraftRequest request =
                new AllocationDraftRequest(
                        10L,
                        List.of(3L, 5L)
                );

        // Employee exists
        when(employeeRepository.existsById(10L))
                .thenReturn(true);

        // Project 3 exists
        when(projectRepository.existsById(3L))
                .thenReturn(true);

        // Project 5 does not exist
        when(projectRepository.existsById(5L))
                .thenReturn(false);

        // ACT + ASSERT
        assertThrows(
                NoSuchElementException.class,
                () -> service.validateReferences(request)
        );

        verify(employeeRepository).existsById(10L);
        verify(projectRepository).existsById(3L);
        verify(projectRepository).existsById(5L);
    }

    // TEST 3: Employee and single project both exist
    @Test
    void shouldAcceptExistingEmployeeAndProject() {

        // ARRANGE
        AllocationDraftRequest request =
                new AllocationDraftRequest(
                        10L,
                        List.of(1L)
                );

        when(employeeRepository.existsById(10L))
                .thenReturn(true);

        when(projectRepository.existsById(1L))
                .thenReturn(true);

        // ACT + ASSERT
        assertDoesNotThrow(
                () -> service.validateReferences(request)
        );

        verify(employeeRepository).existsById(10L);
        verify(projectRepository).existsById(1L);
    }

    // TEST 4: Employee and multiple projects all exist
    @Test
    void shouldAcceptDraftWhenAllProjectsExist() {

        // ARRANGE
        AllocationDraftRequest request =
                new AllocationDraftRequest(
                        10L,
                        List.of(3L, 5L, 8L)
                );

        when(employeeRepository.existsById(10L))
                .thenReturn(true);

        when(projectRepository.existsById(3L))
                .thenReturn(true);

        when(projectRepository.existsById(5L))
                .thenReturn(true);

        when(projectRepository.existsById(8L))
                .thenReturn(true);

        // ACT + ASSERT
        assertDoesNotThrow(
                () -> service.validateReferences(request)
        );

        verify(employeeRepository).existsById(10L);
        verify(projectRepository).existsById(3L);
        verify(projectRepository).existsById(5L);
        verify(projectRepository).existsById(8L);
    }
}
