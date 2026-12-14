
package com.teamflow.auth.repository;

import com.teamflow.auth.model.Role;
import com.teamflow.auth.model.UserAccount;
import com.teamflow.employee.entity.Employee;
import com.teamflow.employee.repository.EmployeeRepository;
import com.teamflow.testsupport.AbstractPostgresIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.open-in-view=false"
})
class UserAccountRepositoryTest
        extends AbstractPostgresIntegrationTest {

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Test
    void findByUsername_shouldReturnEmptyWhenUserDoesNotExist() {

        var result = userAccountRepository
                .findByUsername("nonexistent_user");

        assertTrue(result.isEmpty());
    }


    @Test
    void findByUsername_shouldReturnAccountWhenUserExists() {

        // ARRANGE
        UserAccount account = new UserAccount(
                "admin_test",
                "test-hash",
                Role.ADMIN,
                true,
                null
        );

        userAccountRepository.saveAndFlush(account);

        // ACT
        Optional<UserAccount> result =
                userAccountRepository.findByUsername("admin_test");

        // ASSERT
        assertTrue(result.isPresent());
        assertEquals("admin_test", result.get().getUsername());
        assertEquals(Role.ADMIN, result.get().getRole());
    }


    @Test
    void save_shouldRejectDuplicateUsername() {

        // ARRANGE: First account
        UserAccount first = new UserAccount(
                "duplicate_test",
                "test-hash-1",
                Role.ADMIN,
                true,
                null
        );

        userAccountRepository.saveAndFlush(first);

        // ARRANGE: Another account with same username
        UserAccount second = new UserAccount(
                "duplicate_test",
                "test-hash-2",
                Role.ADMIN,
                true,
                null
        );

        // ACT + ASSERT
        assertThrows(
                DataIntegrityViolationException.class,
                () -> userAccountRepository.saveAndFlush(second)
        );
    }


    @Test
    void save_shouldRejectTwoAccountsLinkedToSameEmployee() {

        // ARRANGE: Create one employee
        Employee rahul = employeeRepository.saveAndFlush(
                new Employee(
                        "Rahul",
                        "rahul.linktest@teamflow.test",
                        "Developer",
                        new BigDecimal("50000.00")
                )
        );

        // First account linked to Rahul
        UserAccount first = new UserAccount(
                "rahul_first",
                "test-hash-1",
                Role.EMPLOYEE,
                true,
                rahul
        );

        userAccountRepository.saveAndFlush(first);

        // Second account linked to the SAME employee
        UserAccount second = new UserAccount(
                "rahul_second",
                "test-hash-2",
                Role.EMPLOYEE,
                true,
                rahul
        );

        // ACT + ASSERT
        assertThrows(
                DataIntegrityViolationException.class,
                () -> userAccountRepository.saveAndFlush(second)
        );
    }

}
