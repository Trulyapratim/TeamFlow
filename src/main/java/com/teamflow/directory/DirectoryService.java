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
    private final com.teamflow.employee.repository.EmployeeRepository employees;
    private final com.teamflow.project.repository.ProjectRepository projects;
    public DirectoryService(EntityManager db, com.teamflow.employee.repository.EmployeeRepository employees,
                            com.teamflow.project.repository.ProjectRepository projects){
        this.db=db;
        this.employees=employees;
        this.projects=projects;
    }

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

    private static String term(String search){return search.strip().toLowerCase(Locale.ROOT);}

    public PageResult<EmployeeResponse> employees(String search,String designation,Boolean assigned,
                                                  org.springframework.data.domain.Pageable page){
        var text=term(search);
        org.springframework.data.jpa.domain.Specification<Employee> spec=(e,q,b)->{
            var filter=b.or(b.gt(b.locate(b.lower(e.get("name")),text),0),
                    b.gt(b.locate(b.lower(e.get("email")),text),0),
                    b.gt(b.locate(b.lower(e.get("designation")),text),0));
            if(!designation.isBlank()) filter=b.and(filter,b.equal(b.lower(e.get("designation")),term(designation)));
            if(assigned!=null) filter=b.and(filter,assigned?b.isNotEmpty(e.get("projects")):b.isEmpty(e.get("projects")));
            return filter;
        };
        return PageResult.from(employees.findAll(spec,page).map(DirectoryService::summary));
    }

    public PageResult<ProjectResponse> projects(String search,ProjectStatus status,Boolean hasCapacity,
                                                org.springframework.data.domain.Pageable page){
        var text=term(search);
        org.springframework.data.jpa.domain.Specification<Project> spec=(p,q,b)->{
            var filter=b.or(b.gt(b.locate(b.lower(p.get("projectName")),text),0),
                    b.gt(b.locate(b.lower(p.get("clientName")),text),0));
            if(status!=null) filter=b.and(filter,b.equal(p.get("status"),status));
            if(hasCapacity!=null){
                var available=b.and(b.notEqual(p.get("status"),ProjectStatus.COMPLETED),
                        b.lt(b.size(p.<Set<Employee>>get("employees")),p.<Integer>get("maxTeamSize")));
                filter=b.and(filter,hasCapacity?available:b.not(available));
            }
            return filter;
        };
        return PageResult.from(projects.findAll(spec,page).map(ProjectResponse::from));
    }

    static final Map<String,String> ORDER=Map.of("employeeId","e.id","projectId","p.id",
            "employeeName","e.name","projectName","p.projectName","status","p.status");

    public PageResult<Assignment> assignments(String search,Long employeeId,Long projectId,ProjectStatus status,
                                               org.springframework.data.domain.Pageable page){
        String from=" from Project p join p.employees e where (locate(:text,lower(e.name))>0 or locate(:text,lower(p.projectName))>0)";
        Map<String,Object> params=new HashMap<>();
        params.put("text",term(search));
        if(employeeId!=null){from+=" and e.id=:employee";params.put("employee",employeeId);}
        if(projectId!=null){from+=" and p.id=:project";params.put("project",projectId);}
        if(status!=null){from+=" and p.status=:status";params.put("status",status);}
        String order=page.getSort().stream().map(o->ORDER.get(o.getProperty())+" "+o.getDirection())
                .collect(java.util.stream.Collectors.joining(","));
        var rows=db.createQuery("select e.id,e.name,p.id,p.projectName,p.status"+from+" order by "+order,Assignment.class);
        var count=db.createQuery("select count(e)"+from,Long.class);
        params.forEach(rows::setParameter);
        params.forEach(count::setParameter);
        var content=rows.setFirstResult((int)page.getOffset()).setMaxResults(page.getPageSize()).getResultList();
        return PageResult.from(new org.springframework.data.domain.PageImpl<>(content,page,count.getSingleResult()));
    }
}
