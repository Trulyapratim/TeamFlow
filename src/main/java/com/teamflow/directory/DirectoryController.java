package com.teamflow.directory;

import org.springframework.web.bind.annotation.*;
import java.util.List;
import com.teamflow.employee.dto.EmployeeResponse;
import com.teamflow.project.dto.ProjectResponse;

@RestController
@RequestMapping("/api")
public class DirectoryController {
    private final DirectoryService service;
    public DirectoryController(DirectoryService service){this.service=service;}

    @GetMapping("/projects/{id}/employees")
    List<EmployeeResponse> members(@PathVariable Long id){return service.members(id);}

    @GetMapping("/employees/{id}/projects")
    List<ProjectResponse> projects(@PathVariable Long id){return service.projects(id);}

    @GetMapping("/employees/search")
    PageResult<EmployeeResponse> employees(@RequestParam(defaultValue="") String search,
            @RequestParam(defaultValue="") String designation,@RequestParam(required=false) Boolean assigned,
            @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="10") int size,
            @RequestParam(defaultValue="id,asc") String sort){
        return service.employees(search,designation,assigned,PageResult.request(page,size,sort,
                java.util.Set.of("id","name","designation","email","salary"),"id"));
    }

    @GetMapping("/projects/search")
    PageResult<ProjectResponse> projects(@RequestParam(defaultValue="") String search,
            @RequestParam(required=false) com.teamflow.project.entity.ProjectStatus status,
            @RequestParam(required=false) Boolean hasCapacity,@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="10") int size,@RequestParam(defaultValue="id,asc") String sort){
        return service.projects(search,status,hasCapacity,PageResult.request(page,size,sort,
                java.util.Set.of("id","projectName","clientName","budget","maxTeamSize","status","startDate"),"id"));
    }

    @GetMapping("/admin/allocations")
    PageResult<DirectoryService.Assignment> assignments(@RequestParam(defaultValue="") String search,
            @RequestParam(required=false) Long employeeId,@RequestParam(required=false) Long projectId,
            @RequestParam(required=false) com.teamflow.project.entity.ProjectStatus status,
            @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="10") int size,
            @RequestParam(defaultValue="employeeId,asc") String sort){
        if(employeeId!=null && employeeId<=0 || projectId!=null && projectId<=0) throw new IllegalArgumentException();
        return service.assignments(search,employeeId,projectId,status,PageResult.request(page,size,sort,
                DirectoryService.ORDER.keySet(),"employeeId","projectId"));
    }
}
