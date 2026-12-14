package com.teamflow.auth.repository;

import com.teamflow.auth.model.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserAccountRepository
        extends JpaRepository<UserAccount, Long> {

    boolean existsByRole(com.teamflow.auth.model.Role role);
    Optional<UserAccount> findByEmployeeId(Long id);
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths="employee")
    Optional<UserAccount> findByUsername(String username);
}
