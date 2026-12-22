package com.teamflow.project.integration;

import com.teamflow.allocation.exception.AllocationConflictException;
import com.teamflow.employee.entity.Employee;
import com.teamflow.employee.repository.EmployeeRepository;
import com.teamflow.project.dto.ProjectUpdateRequest;
import com.teamflow.project.entity.Project;
import com.teamflow.project.entity.ProjectStatus;
import com.teamflow.project.repository.ProjectRepository;
import com.teamflow.project.service.ProjectService;

import com.teamflow.testsupport.AbstractPostgresIntegrationTest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.open-in-view=false",
        "spring.datasource.hikari.maximum-pool-size=5"
})
class ProjectConcurrencyIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private ProjectService projectService;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;


    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.update("DELETE FROM employee_project");
        jdbcTemplate.update("DELETE FROM user_accounts");
        employeeRepository.deleteAll();
        projectRepository.deleteAll();
    }


    @RepeatedTest(10)
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void concurrentAssignments_shouldNotExceedProjectCapacity() throws Exception {

        // Arrange: Create a project with capacity 5.
        Project project = projectRepository.save(
                new Project(
                        "Concurrency Test",
                        "TeamFlow",
                        LocalDate.now(),
                        new BigDecimal("100000.00"),
                        5,
                        ProjectStatus.ACTIVE
                )
        );

        Long projectId = project.getId();

        // Assign four employees sequentially.
        for (int i = 1; i <= 4; i++) {
            Employee employee = createEmployee(
                    "Existing Employee " + i,
                    "existing" + i + "@teamflow.test"
            );

            assertTrue(
                    projectService.assignEmployeeToProject(
                            projectId,
                            employee.getId()
                    )
            );
        }

        // Create two employees competing for the final seat.
        Employee employeeA = createEmployee(
                "Concurrent Employee A",
                "concurrent.a@teamflow.test"
        );

        Employee employeeB = createEmployee(
                "Concurrent Employee B",
                "concurrent.b@teamflow.test"
        );

        // Both threads must reach the starting barrier.
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<AssignmentResult> futureA = executor.submit(
                    () -> attemptAssignment(
                            projectId,
                            employeeA.getId(),
                            ready,
                            start
                    )
            );

            Future<AssignmentResult> futureB = executor.submit(
                    () -> attemptAssignment(
                            projectId,
                            employeeB.getId(),
                            ready,
                            start
                    )
            );

            // Wait until both threads are ready.
            assertTrue(
                    ready.await(10, TimeUnit.SECONDS),
                    "Both assignment threads should become ready"
            );

            // Release both threads simultaneously.
            start.countDown();

            AssignmentResult resultA = futureA.get(15, TimeUnit.SECONDS);
            AssignmentResult resultB = futureB.get(15, TimeUnit.SECONDS);

            List<AssignmentResult> results = List.of(resultA, resultB);

            // Exactly one assignment must succeed.
            assertEquals(
                    1,
                    results.stream()
                            .filter(result -> result == AssignmentResult.ASSIGNED)
                            .count()
            );

            // Exactly one assignment must be rejected.
            assertEquals(
                    1,
                    results.stream()
                            .filter(result -> result == AssignmentResult.CONFLICT)
                            .count()
            );

            // Verify actual PostgreSQL state.
            Integer finalTeamSize = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM employee_project WHERE project_id = ?",
                    Integer.class,
                    projectId
            );

            assertEquals(5, finalTeamSize);

        } finally {
            // Always release threads and close the executor.
            start.countDown();
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    @RepeatedTest(10)
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void concurrentCapacityUpdateAndAssignment_shouldPreserveCapacity() throws Exception {

        // Arrange: Project capacity 5, current team size 4.
        Project project = projectRepository.save(
                new Project(
                        "Capacity Race Test",
                        "TeamFlow",
                        LocalDate.now(),
                        new BigDecimal("100000.00"),
                        5,
                        ProjectStatus.ACTIVE
                )
        );
        Long projectId = project.getId();

        // Assign four employees sequentially.
        for (int i = 1; i <= 4; i++) {
            Employee employee = createEmployee(
                    "Team Member " + i,
                    "member" + i + "@teamflow.test"
            );
            projectService.assignEmployeeToProject(projectId, employee.getId());
        }

        // Employee attempting to take the 5th slot
        Employee employee5 = createEmployee(
                "Concurrent Employee 5",
                "concurrent.5@teamflow.test"
        );

        // Update request attempting to reduce max capacity to 4
        ProjectUpdateRequest updateRequest = new ProjectUpdateRequest(
                "Capacity Race Test",
                "TeamFlow",
                LocalDate.now(),
                new BigDecimal("100000.00"),
                4,
                ProjectStatus.ACTIVE
        );

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<AssignmentResult> assignmentFuture = executor.submit(
                    () -> attemptAssignment(
                            projectId,
                            employee5.getId(),
                            ready,
                            start
                    )
            );

            Future<CapacityRaceResult> updateFuture = executor.submit(
                    () -> attemptCapacityReduction(
                            projectId,
                            updateRequest,
                            ready,
                            start
                    )
            );

            assertTrue(
                    ready.await(10, TimeUnit.SECONDS),
                    "Both threads should become ready"
            );

            start.countDown();

            AssignmentResult assignmentResult = assignmentFuture.get(15, TimeUnit.SECONDS);
            CapacityRaceResult updateResult = updateFuture.get(15, TimeUnit.SECONDS);

            // Both cannot succeed: if we assign a 5th employee, we can't reduce capacity to 4. 
            // If we reduce capacity to 4, we can't assign a 5th employee.
            boolean exactlyOneSucceeded =
                    (assignmentResult == AssignmentResult.ASSIGNED && updateResult == CapacityRaceResult.CONFLICT) ||
                            (assignmentResult == AssignmentResult.CONFLICT && updateResult == CapacityRaceResult.SUCCESS);

            assertTrue(exactlyOneSucceeded, "Operations should conflict; exactly one must succeed");

            Integer finalTeamSize = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM employee_project WHERE project_id = ?",
                    Integer.class,
                    projectId
            );

            Project finalProject = projectRepository.findById(projectId).orElseThrow();

            if (assignmentResult == AssignmentResult.ASSIGNED) {
                assertEquals(5, finalTeamSize);
                assertEquals(5, finalProject.getMaxTeamSize());
            } else {
                assertEquals(4, finalTeamSize);
                assertEquals(4, finalProject.getMaxTeamSize());
            }
        } finally {
            start.countDown();
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    private Employee createEmployee(String name, String email) {
        Employee employee = new Employee(
                name,
                email,
                "Developer",
                new BigDecimal("50000.00")
        );
        return employeeRepository.save(employee);
    }

    private AssignmentResult attemptAssignment(
            Long projectId,
            Long employeeId,
            CountDownLatch ready,
            CountDownLatch start
    ) {
        ready.countDown();
        try {
            if (!start.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Concurrent assignment start timed out");
            }
            boolean assigned = projectService.assignEmployeeToProject(projectId, employeeId);
            return assigned ? AssignmentResult.ASSIGNED : AssignmentResult.NOT_FOUND;

        } catch (AllocationConflictException exception) {
            return AssignmentResult.CONFLICT;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Assignment thread was interrupted", exception);
        }
    }

    private CapacityRaceResult attemptCapacityReduction(
            Long projectId,
            ProjectUpdateRequest request,
            CountDownLatch ready,
            CountDownLatch start
    ) {
        ready.countDown();
        try {
            if (!start.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Concurrent capacity update start timed out");
            }
            projectService.updateProject(projectId, request);
            return CapacityRaceResult.SUCCESS;
        } catch (AllocationConflictException exception) {
            return CapacityRaceResult.CONFLICT;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Update thread was interrupted", exception);
        }
    }

    private enum AssignmentResult {
        ASSIGNED,
        CONFLICT,
        NOT_FOUND
    }

    private enum CapacityRaceResult {
        SUCCESS,
        CONFLICT
    }
}