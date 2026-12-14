package com.teamflow.directory;

import com.teamflow.employee.dto.EmployeeResponse;
import com.teamflow.employee.entity.Employee;
import com.teamflow.project.dto.ProjectResponse;
import com.teamflow.project.entity.*;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
@Transactional(readOnly=true)
public class DirectoryService {
    private final EntityManager db;
    public DirectoryService(EntityManager db){this.db=db;}

    static EmployeeResponse summary(Employee e){
        return new EmployeeResponse(e.getId(),e.getName(),e.getEmail(),e.getDesignation(),e.getSalary());
    }

    public List<EmployeeResponse> members(Long id){
        var project=Optional.ofNullable(db.find(Project.class,id)).orElseThrow();
        return project.getEmployees().stream().map(DirectoryService::summary)
            .sorted(Comparator.comparing(EmployeeResponse::id)).toList();
    }

    public List<ProjectResponse> projects(Long id){
        if(db.find(Employee.class,id)==null) throw new NoSuchElementException();
        return db.createQuery("select p from Project p join p.employees e where e.id=:id order by p.id",Project.class)
            .setParameter("id",id).getResultStream().map(ProjectResponse::from).toList();
    }

    public record Assignment(Long employeeId,String employeeName,Long projectId,String projectName,ProjectStatus status){}
    public List<Assignment> assignments(){
        return db.createQuery("select e.id,e.name,p.id,p.projectName,p.status from Project p join p.employees e order by e.id,p.id",Assignment.class).getResultList();
    }
}
