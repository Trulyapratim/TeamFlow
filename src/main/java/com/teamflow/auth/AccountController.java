package com.teamflow.auth;

import java.security.Principal;
import java.util.Map;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.ApplicationRunner;

@RestController
public class AccountController {
    private final AccountService service;

    public AccountController(AccountService service){this.service=service;}

    @Bean ApplicationRunner initialAdmin(@Value("${TEAMFLOW_BOOTSTRAP:false}") boolean enabled,
            @Value("${TEAMFLOW_ADMIN_USERNAME:}") String name,@Value("${TEAMFLOW_ADMIN_PASSWORD:}") String password){
        return args->{if(enabled) service.bootstrap(name,password);};
    }

    record Initial(String initialPassword){
        @Override public String toString(){return "Initial[redacted]";}
    }
    record Status(Boolean enabled){}
    record Change(String currentPassword,String newPassword){
        @Override public String toString(){return "Change[redacted]";}
    }

    @GetMapping("/api/admin/accounts")
    java.util.List<AccountService.EmployeeAccess> accounts() {
        return service.employeeAccess();
    }

    @PostMapping("/api/admin/employees/{employeeId}/account")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String,Long> create(@PathVariable Long employeeId,@RequestBody Initial request){
        return Map.of("accountId",service.provision(employeeId,request.initialPassword()));
    }

    @PatchMapping("/api/admin/accounts/{accountId}/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void status(@PathVariable Long accountId,@RequestBody Status request,Principal caller){
        if(request.enabled()==null) throw new IllegalArgumentException();
        service.status(accountId,caller.getName(),request.enabled());
    }

    @PostMapping("/api/auth/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void change(@RequestBody Change request,Principal caller,jakarta.servlet.http.HttpServletRequest http){
        service.change(caller.getName(),request.currentPassword(),request.newPassword());
        http.getSession().invalidate();
    }
}
