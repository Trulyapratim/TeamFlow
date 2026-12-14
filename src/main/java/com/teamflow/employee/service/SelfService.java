package com.teamflow.employee.service;

import com.teamflow.auth.repository.UserAccountRepository;
import com.teamflow.auth.model.Role;
import com.teamflow.employee.entity.Employee;
import com.teamflow.project.entity.ProjectStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional(readOnly=true)
public class SelfService {
    private final UserAccountRepository accounts;
    public SelfService(UserAccountRepository accounts){this.accounts=accounts;}

    public record Profile(long id,String name,String email,String designation,java.math.BigDecimal salary){}
    public record Assignment(long projectId,String projectName,String clientName,java.time.LocalDate startDate,ProjectStatus status){}

    private Employee owner(String username){
        return accounts.findByUsername(username)
            .filter(a->a.isEnabled() && a.getRole()==Role.EMPLOYEE)
            .map(a->a.getEmployee())
            .orElseThrow(()->new org.springframework.security.access.AccessDeniedException("No employee link"));
    }

    public Profile profile(String username){
        var e=owner(username);
        return new Profile(e.getId(),e.getName(),e.getEmail(),e.getDesignation(),e.getSalary());
    }

    public List<Assignment> projects(String username){
        return owner(username).getProjects().stream()
            .map(p->new Assignment(p.getId(),p.getProjectName(),p.getClientName(),p.getStartDate(),p.getStatus()))
            .sorted(java.util.Comparator.comparingLong(Assignment::projectId)).toList();
    }
}
