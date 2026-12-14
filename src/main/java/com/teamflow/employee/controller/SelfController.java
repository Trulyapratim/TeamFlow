package com.teamflow.employee.controller;

import com.teamflow.employee.service.SelfService;
import java.security.Principal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/employee")
public class SelfController {
    private final SelfService service;
    public SelfController(SelfService service){this.service=service;}

    @GetMapping("/me") SelfService.Profile profile(Principal user){
        return service.profile(user.getName());
    }

    @GetMapping("/my-projects") java.util.List<SelfService.Assignment> projects(Principal user){
        return service.projects(user.getName());
    }
}
