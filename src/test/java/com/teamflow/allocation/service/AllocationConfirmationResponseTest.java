
package com.teamflow.allocation.service;

import com.teamflow.allocation.dto.AllocationDraftResponse;
import com.teamflow.allocation.dto.AllocationConfirmationResponse;
import com.teamflow.allocation.exception.AllocationConflictException;
import com.teamflow.employee.entity.Employee;
import com.teamflow.employee.repository.EmployeeRepository;
import com.teamflow.project.entity.Project;
import com.teamflow.project.entity.ProjectStatus;
import com.teamflow.project.repository.ProjectRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AllocationConfirmationServiceTest {

    @Mock
    EmployeeRepository employeeRepository;

    @Mock
    ProjectRepository projectRepository;

    @InjectMocks
    AllocationDraftService service;

    // Reusable test employee
    private Employee employee() {
        Employee employee = new Employee(
                "Aman",
                "aman@example.com",
                "Developer",
                new BigDecimal("50000")
        );
        employee.setId(10L);
        return employee;
    }

    // Reusable test project
    private Project project(
            long id,
            ProjectStatus status,
            int capacity
    ) {
        Project project = new Project(
                "Project " + id,
                "Test Client",
                LocalDate.of(2026, 12, 1),
                new BigDecimal("100000"),
                capacity,
                status
        );
        project.setId(id);
        return project;
    }

    @Test
    void confirmDraft_validProjects_assignsToAllProjects()
            throws Exception {

        // ARRANGE
        Employee employee = employee();
        Project project3 = project(3L, ProjectStatus.ACTIVE, 3);
        Project project5 = project(5L, ProjectStatus.PLANNED, 2);

        when(employeeRepository.findById(10L))
                .thenReturn(Optional.of(employee));

        when(projectRepository.findByIdForUpdate(3L))
                .thenReturn(Optional.of(project3));

        when(projectRepository.findByIdForUpdate(5L))
                .thenReturn(Optional.of(project5));

        // Deliberately reversed project IDs
        AllocationDraftResponse draft =
                new AllocationDraftResponse(
                        10L,
                        List.of(5L, 3L)
                );

        // ACT
        AllocationConfirmationResponse result =
                service.confirmDraft(draft);

        // ASSERT: Both projects contain the employee
        assertTrue(project3.getEmployees().contains(employee));
        assertTrue(project5.getEmployees().contains(employee));

        assertEquals(2, result.assignedCount());
        assertEquals(10L, result.employeeId());
        assertEquals(2, result.assignedProjects().size());

        // Verify ascending locking order: 3 before 5
        InOrder order = inOrder(projectRepository);

        order.verify(projectRepository)
                .findByIdForUpdate(3L);

        order.verify(projectRepository)
                .findByIdForUpdate(5L);
    }

    @Test
    void confirmDraft_completedProject_preventsAllAssignments() {

        // ARRANGE
        Employee employee = employee();

        Project project3 = project(
                3L, ProjectStatus.ACTIVE, 3
        );

        Project project5 = project(
                5L, ProjectStatus.COMPLETED, 3
        );

        when(employeeRepository.findById(10L))
                .thenReturn(Optional.of(employee));

        when(projectRepository.findByIdForUpdate(3L))
                .thenReturn(Optional.of(project3));

        when(projectRepository.findByIdForUpdate(5L))
                .thenReturn(Optional.of(project5));

        AllocationDraftResponse draft =
                new AllocationDraftResponse(
                        10L,
                        List.of(3L, 5L)
                );

        // ACT + ASSERT: One completed project blocks all
        assertThrows(
                AllocationConflictException.class,
                () -> service.confirmDraft(draft)
        );

        // Neither project should be modified
        assertTrue(project3.getEmployees().isEmpty());
        assertTrue(project5.getEmployees().isEmpty());
    }
}
