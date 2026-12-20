
package com.teamflow.allocation.integration;

import com.teamflow.allocation.dto.AllocationDraftResponse;
import com.teamflow.allocation.exception.AllocationConflictException;
import com.teamflow.allocation.service.AllocationDraftService;
import com.teamflow.employee.entity.Employee;
import com.teamflow.employee.repository.EmployeeRepository;
import com.teamflow.project.entity.Project;
import com.teamflow.project.entity.ProjectStatus;
import com.teamflow.project.repository.ProjectRepository;
import com.teamflow.testsupport.AbstractPostgresIntegrationTest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Timeout;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.open-in-view=false",
        "spring.datasource.hikari.maximum-pool-size=5"
})
class AllocationConfirmationIntegrationTest
        extends AbstractPostgresIntegrationTest {

    @Autowired
    AllocationDraftService allocationDraftService;

    @Autowired
    EmployeeRepository employeeRepository;

    @Autowired
    ProjectRepository projectRepository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.update("DELETE FROM employee_project");
        jdbcTemplate.update("DELETE FROM user_accounts");
        employeeRepository.deleteAll();
        projectRepository.deleteAll();
    }

    private Employee createEmployee(String name, String email) {
        return employeeRepository.save(
                new Employee(
                        name,
                        email,
                        "Developer",
                        new BigDecimal("50000.00")
                )
        );
    }

    private Project createProject(
            String name,
            int capacity,
            ProjectStatus status
    ) {
        return projectRepository.save(
                new Project(
                        name,
                        "TeamFlow",
                        LocalDate.now(),
                        new BigDecimal("100000.00"),
                        capacity,
                        status
                )
        );
    }

    private int assignmentCount(Long projectId) {
        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM employee_project
                WHERE project_id = ?
                """,
                Integer.class,
                projectId
        );

        return count;
    }

    // TEST 1: Real database persistence
    @Test
    void confirmDraft_validProjects_persistsBothAssignments() {

        Employee employee = createEmployee(
                "Aman", "aman@teamflow.test"
        );

        Project projectA = createProject(
                "Alpha", 3, ProjectStatus.ACTIVE
        );

        Project projectB = createProject(
                "Beta", 2, ProjectStatus.PLANNED
        );

        AllocationDraftResponse draft =
                new AllocationDraftResponse(
                        employee.getId(),
                        List.of(projectB.getId(), projectA.getId())
                );

        var result = allocationDraftService.confirmDraft(draft);

        assertEquals(2, result.assignedCount());

        // Check actual PostgreSQL join-table rows
        assertEquals(1, assignmentCount(projectA.getId()));
        assertEquals(1, assignmentCount(projectB.getId()));
    }

    // TEST 2: Validation failure prevents all writes
    @Test
    void confirmDraft_completedProject_persistsNothing() {

        Employee employee = createEmployee(
                "Aman", "aman@teamflow.test"
        );

        Project validProject = createProject(
                "Alpha", 3, ProjectStatus.ACTIVE
        );

        Project completedProject = createProject(
                "Beta", 3, ProjectStatus.COMPLETED
        );

        AllocationDraftResponse draft =
                new AllocationDraftResponse(
                        employee.getId(),
                        List.of(
                                validProject.getId(),
                                completedProject.getId()
                        )
                );

        assertThrows(
                AllocationConflictException.class,
                () -> allocationDraftService.confirmDraft(draft)
        );

        assertEquals(0, assignmentCount(validProject.getId()));
        assertEquals(0, assignmentCount(completedProject.getId()));
    }

    // TEST 3: Two transactions competing for one seat
    @RepeatedTest(3)
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void confirmDraft_concurrentRequests_doNotExceedCapacity()
            throws Exception {

        Project project = createProject(
                "One Seat Project",
                1,
                ProjectStatus.ACTIVE
        );

        Employee employeeA = createEmployee(
                "Employee A", "a@teamflow.test"
        );

        Employee employeeB = createEmployee(
                "Employee B", "b@teamflow.test"
        );

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        try {
            Future<Boolean> futureA = executor.submit(
                    () -> attemptConfirmation(
                            employeeA.getId(),
                            project.getId(),
                            ready,
                            start
                    )
            );

            Future<Boolean> futureB = executor.submit(
                    () -> attemptConfirmation(
                            employeeB.getId(),
                            project.getId(),
                            ready,
                            start
                    )
            );

            assertTrue(ready.await(10, TimeUnit.SECONDS));

            // Release both requests together
            start.countDown();

            boolean resultA = futureA.get(15, TimeUnit.SECONDS);
            boolean resultB = futureB.get(15, TimeUnit.SECONDS);

            // Exactly one succeeds
            int successful = (resultA ? 1 : 0)
                    + (resultB ? 1 : 0);

            assertEquals(1, successful);

            // PostgreSQL must never contain two assignments
            assertEquals(1, assignmentCount(project.getId()));

        } finally {
            start.countDown();
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    private boolean attemptConfirmation(
            Long employeeId,
            Long projectId,
            CountDownLatch ready,
            CountDownLatch start
    ) throws Exception {

        ready.countDown();

        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException(
                    "Concurrent start timed out"
            );
        }

        try {
            allocationDraftService.confirmDraft(
                    new AllocationDraftResponse(
                            employeeId,
                            List.of(projectId)
                    )
            );
            return true;

        } catch (AllocationConflictException ex) {
            return false;
        }
    }


    @Test
    void confirmDraft_databaseWriteFailure_rollsBackAllAssignments() {

        // ARRANGE: Both projects are valid
        Employee employee = createEmployee(
                "Rollback Employee",
                "rollback@teamflow.test"
        );

        Project projectA = createProject(
                "Alpha", 3, ProjectStatus.ACTIVE
        );

        Project projectB = createProject(
                "Beta", 3, ProjectStatus.ACTIVE
        );

        AllocationDraftResponse draft =
                new AllocationDraftResponse(
                        employee.getId(),
                        List.of(projectA.getId(), projectB.getId())
                );

        // Force PostgreSQL to reject an assignment to project B
        String constraintName = "allocation_rollback_test_block_project";

        jdbcTemplate.execute(
                "ALTER TABLE employee_project ADD CONSTRAINT "
                        + constraintName
                        + " CHECK (project_id <> "
                        + projectB.getId()
                        + ")"
        );

        try {
            // ACT: Confirmation should fail during database write
            assertThrows(
                    RuntimeException.class,
                    () -> allocationDraftService.confirmDraft(draft)
            );

            // ASSERT: Neither assignment should be persisted
            assertEquals(0, assignmentCount(projectA.getId()));
            assertEquals(0, assignmentCount(projectB.getId()));

        } finally {
            // Remove the temporary test constraint
            jdbcTemplate.execute(
                    "ALTER TABLE employee_project DROP CONSTRAINT IF EXISTS "
                            + constraintName
            );
        }
    }

}
