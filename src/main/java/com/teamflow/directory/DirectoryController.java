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

    @GetMapping("/admin/allocations")
    List<DirectoryService.Assignment> assignments(){return service.assignments();}
}
