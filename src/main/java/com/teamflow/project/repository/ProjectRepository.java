package com.teamflow.project.repository;

import com.teamflow.project.entity.Project;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long>, org.springframework.data.jpa.repository.JpaSpecificationExecutor<Project> {

    // Existing methods inherited from JpaRepository

    // @Lock requests a database lock
    // PESSIMISTIC_WRITE prevents competing transactions from simultaneously acquiring conflicting locks.

    // findByIdForUpdate() retrieves the locked project.
    //@Transactional keeps that lock until the transaction commits or rolls back.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Project p WHERE p.id = :id")
    Optional<Project> findByIdForUpdate(@Param("id") Long id);
}
