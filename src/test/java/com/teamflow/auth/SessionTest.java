package com.teamflow.auth;

import com.teamflow.auth.model.*;
import com.teamflow.auth.repository.UserAccountRepository;
import com.teamflow.testsupport.AbstractPostgresIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties="spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureMockMvc
class SessionTest extends AbstractPostgresIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UserAccountRepository accounts;
    @Autowired BCryptPasswordEncoder encoder;

    MockHttpSession login(String name,String password) throws Exception {
        return (MockHttpSession)mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json")
                .content("{\"username\":\""+name+"\",\"password\":\""+password+"\"}"))
                .andExpect(status().isOk()).andReturn().getRequest().getSession(false);
    }

    @Test void sessionLifecycle() throws Exception {
        accounts.save(new UserAccount("boss",encoder.encode("secret"),Role.ADMIN,true,null));
        mvc.perform(get("/api/auth/csrf")).andExpect(jsonPath("$.token").isNotEmpty());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login")).andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json")
                .content("{\"username\":\"boss\",\"password\":\"wrong\"}")).andExpect(status().isUnauthorized());
        var session=login("boss","secret");
        mvc.perform(get("/api/auth/me").session(session)).andExpect(jsonPath("$.role").value("ADMIN"));
        mvc.perform(post("/api/auth/logout").session(session).with(csrf())).andExpect(status().isNoContent());
        org.junit.jupiter.api.Assertions.assertTrue(session.isInvalid());
    }
    @Autowired AccountService service;
    @Autowired com.teamflow.employee.repository.EmployeeRepository employees;
    @Autowired com.teamflow.employee.service.EmployeeService employeeService;

    @Test void accountLifecycle() throws Exception {
        var employee=employees.save(new com.teamflow.employee.entity.Employee("Test","new@example.org","QA",java.math.BigDecimal.TEN));
        var id=service.provision(employee.getId(),"initial-secret");
        var session=login(employee.getEmail(),"initial-secret");
        mvc.perform(get("/api/employee/me").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/change-password").session(session).with(csrf()).contentType("application/json")
            .content("{\"currentPassword\":\"initial-secret\",\"newPassword\":\"changed-secret\"}"))
            .andExpect(status().isNoContent());
        var active=login(employee.getEmail(),"changed-secret");
        service.status(id,"operator",false);
        mvc.perform(get("/api/auth/me").session(active)).andExpect(status().isUnauthorized());
        employeeService.deleteEmployeeById(employee.getId());
        org.junit.jupiter.api.Assertions.assertFalse(accounts.existsById(id));
    }
    @Test void employeeOnlySeesOwnProfile() throws Exception {
        var e=employees.save(new com.teamflow.employee.entity.Employee("Owner","own@example.org","QA",java.math.BigDecimal.TEN));
        accounts.save(new UserAccount(e.getEmail(),encoder.encode("secret"),Role.EMPLOYEE,true,e));
        var session=login(e.getEmail(),"secret");
        mvc.perform(get("/api/employee/me?employeeId=999").session(session))
            .andExpect(jsonPath("$.id").value(e.getId())).andExpect(jsonPath("$.passwordHash").doesNotExist());
        mvc.perform(get("/api/employee/my-projects").session(session)).andExpect(content().json("[]"));
        mvc.perform(get("/api/employees").session(session)).andExpect(status().isForbidden());
    }
    @Autowired com.teamflow.project.repository.ProjectRepository projects;

    @Test void assignmentViews() throws Exception {
        accounts.save(new UserAccount("manager",encoder.encode("secret"),Role.ADMIN,true,null));
        var session=login("manager","secret");
        var e=employees.save(new com.teamflow.employee.entity.Employee("Member","member@example.org","QA",java.math.BigDecimal.TEN));
        var p=new com.teamflow.project.entity.Project("Demo","Client",java.time.LocalDate.now(),
                java.math.BigDecimal.TEN,3,com.teamflow.project.entity.ProjectStatus.ACTIVE);
        projects.save(p);
        mvc.perform(post("/api/admin/allocations/draft").session(session).with(csrf()).contentType("application/json")
            .content("{\"employeeId\":"+e.getId()+",\"projectIds\":["+p.getId()+"]}")).andExpect(status().is2xxSuccessful());
        mvc.perform(post("/api/admin/allocations/confirm").session(session).with(csrf())).andExpect(status().is2xxSuccessful());
        mvc.perform(get("/api/employees/"+e.getId()+"/projects").session(session))
            .andExpect(jsonPath("$[0].utilizationPercentage").value(33.33)).andExpect(jsonPath("$[0].remainingCapacity").value(2));
        mvc.perform(get("/api/projects/"+p.getId()+"/employees").session(session)).andExpect(jsonPath("$[0].name").value("Member"));
        mvc.perform(get("/api/admin/allocations").session(session)).andExpect(jsonPath("$[0].employeeId").value(e.getId()));
        mvc.perform(get("/api/projects/999999/employees").session(session)).andExpect(status().isNotFound());
    }
}
