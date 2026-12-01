
package com.teamflow.allocation.service;

import com.teamflow.allocation.dto.*;
import com.teamflow.employee.entity.Employee;
import com.teamflow.employee.repository.EmployeeRepository;
import com.teamflow.project.entity.Project;
import com.teamflow.project.entity.ProjectStatus;
import com.teamflow.project.repository.ProjectRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AllocationReviewServiceTest {

    @Mock
    EmployeeRepository employeeRepository;

    @Mock
    ProjectRepository projectRepository;

    @InjectMocks
    AllocationDraftService service;

    @Test
    void reviewDraft_activeProjectWithSpace_allowsConfirmation() {

        // ARRANGE
        Employee employee = mock(Employee.class);
        Project project = mock(Project.class);

        when(employee.getName()).thenReturn("Aman");
        when(employeeRepository.findById(10L))
                .thenReturn(Optional.of(employee));

        when(projectRepository.findById(3L))
                .thenReturn(Optional.of(project));

        when(project.getId()).thenReturn(3L);
        when(project.getProjectName()).thenReturn("Alpha");
        when(project.getStatus()).thenReturn(ProjectStatus.ACTIVE);
        when(project.getMaxTeamSize()).thenReturn(3);
        when(project.getEmployees()).thenReturn(Set.of());

        AllocationDraftResponse draft =
                new AllocationDraftResponse(10L, List.of(3L));

        // ACT
        AllocationReviewResponse result =
                service.reviewDraft(draft);

        // ASSERT
        assertEquals("Aman", result.employee().name());
        assertTrue(result.canConfirm());
        assertEquals(1, result.projects().size());

        var review = result.projects().get(0);

        assertEquals(3, review.remainingCapacity());
        assertEquals(0, review.currentTeamSize());
        assertTrue(review.eligible());
        assertTrue(review.blockingReasons().isEmpty());
    }

    @Test
    void reviewDraft_completedProject_blocksConfirmation() {

        // ARRANGE
        Employee employee = mock(Employee.class);
        Project project = mock(Project.class);

        when(employee.getName()).thenReturn("Aman");
        when(employeeRepository.findById(10L))
                .thenReturn(Optional.of(employee));

        when(projectRepository.findById(5L))
                .thenReturn(Optional.of(project));

        when(project.getId()).thenReturn(5L);
        when(project.getProjectName()).thenReturn("Beta");
        when(project.getStatus()).thenReturn(ProjectStatus.COMPLETED);
        when(project.getMaxTeamSize()).thenReturn(4);
        when(project.getEmployees()).thenReturn(Set.of());

        AllocationDraftResponse draft =
                new AllocationDraftResponse(10L, List.of(5L));

        // ACT
        AllocationReviewResponse result =
                service.reviewDraft(draft);

        // ASSERT
        assertFalse(result.canConfirm());

        var review = result.projects().get(0);

        assertFalse(review.eligible());
        assertFalse(review.blockingReasons().isEmpty());
        assertFalse(result.blockingReasons().isEmpty());
    }


    @Test
    void reviewDraft_fullProject_blocksConfirmation() {

        Employee employee = mock(Employee.class);
        Project project = mock(Project.class);

        Employee member1 = mock(Employee.class);
        Employee member2 = mock(Employee.class);

        when(employee.getName()).thenReturn("Aman");

        when(employeeRepository.findById(10L))
                .thenReturn(Optional.of(employee));

        when(projectRepository.findById(3L))
                .thenReturn(Optional.of(project));

        when(project.getId()).thenReturn(3L);
        when(project.getProjectName()).thenReturn("Alpha");
        when(project.getStatus()).thenReturn(ProjectStatus.ACTIVE);
        when(project.getMaxTeamSize()).thenReturn(2);

        when(member1.getId()).thenReturn(20L);
        when(member2.getId()).thenReturn(21L);

        when(project.getEmployees())
                .thenReturn(Set.of(member1, member2));

        AllocationDraftResponse draft =
                new AllocationDraftResponse(10L, List.of(3L));

        AllocationReviewResponse result = service.reviewDraft(draft);

        assertFalse(result.canConfirm());

        var review = result.projects().get(0);

        assertEquals(2, review.currentTeamSize());
        assertEquals(0, review.remainingCapacity());
        assertFalse(review.alreadyAssigned());
        assertFalse(review.eligible());
        assertFalse(review.blockingReasons().isEmpty());
    }

    @Test
    void reviewDraft_alreadyAssignedEmployee_blocksConfirmation() {

        Employee employee = mock(Employee.class);
        Project project = mock(Project.class);

        when(employee.getId()).thenReturn(10L);
        when(employee.getName()).thenReturn("Aman");

        when(employeeRepository.findById(10L))
                .thenReturn(Optional.of(employee));

        when(projectRepository.findById(3L))
                .thenReturn(Optional.of(project));

        when(project.getId()).thenReturn(3L);
        when(project.getProjectName()).thenReturn("Alpha");
        when(project.getStatus()).thenReturn(ProjectStatus.ACTIVE);
        when(project.getMaxTeamSize()).thenReturn(3);

        // Employee 10 already belongs to this project
        when(project.getEmployees())
                .thenReturn(Set.of(employee));

        AllocationDraftResponse draft =
                new AllocationDraftResponse(10L, List.of(3L));

        AllocationReviewResponse result = service.reviewDraft(draft);

        assertFalse(result.canConfirm());

        var review = result.projects().get(0);

        assertEquals(1, review.currentTeamSize());
        assertEquals(2, review.remainingCapacity());
        assertTrue(review.alreadyAssigned());
        assertFalse(review.eligible());
        assertFalse(review.blockingReasons().isEmpty());
    }

}
