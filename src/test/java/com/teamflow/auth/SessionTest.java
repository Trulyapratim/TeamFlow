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
        mvc.perform(get("/api/admin/allocations").session(session)).andExpect(jsonPath("$.content[0].employeeId").value(e.getId()));
        mvc.perform(get("/api/employees/search?search=MEM&assigned=true&designation=qa&sort=name,desc").session(session))
                .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/projects/search?status=ACTIVE&hasCapacity=true&size=1").session(session))
                .andExpect(jsonPath("$.content[0].assignedEmployeeCount").value(1));
        mvc.perform(get("/api/admin/allocations?search=client&page=4").session(session)).andExpect(jsonPath("$.content").isEmpty());
        for(String query: java.util.List.of("sort=password","size=101","page=-1","assigned=nope"))
            mvc.perform(get("/api/employees/search?"+query).session(session)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/projects/999999/employees").session(session)).andExpect(status().isNotFound());
    }
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;

    @Test @org.springframework.transaction.annotation.Transactional
    void baselineUpgradesExistingRowsAndCanRepeat() throws Exception {
        jdbc.execute("create temporary table user_accounts(id bigint primary key) on commit drop");
        jdbc.execute("insert into user_accounts values (1)");
        var migration=new org.springframework.core.io.ClassPathResource("db/migration/V1__account_sessions.sql");
        for(int i=0;i<2;i++) for(String statement:migration.getContentAsString(java.nio.charset.StandardCharsets.UTF_8).split(";")){
            if(!statement.isBlank()) jdbc.execute(statement);
        }
        org.junit.jupiter.api.Assertions.assertEquals(1,jdbc.queryForObject(
            "select count(*) from user_accounts where not password_change_required and session_version=0",Integer.class));
    }

    @Test @org.springframework.transaction.annotation.Transactional
    void legacyRoleConstraintUpgradesAndAllowsEmployeeLogin() throws Exception {
        jdbc.execute("create temporary table user_accounts(role text check(role in ('ADMIN','Employee'))) on commit drop");
        jdbc.execute("insert into user_accounts values ('ADMIN'), ('Employee')");
        var script = new org.springframework.core.io.ClassPathResource("db/migration/V2__employee_role.sql");
        for (int i = 0; i < 2; i++) {
            org.springframework.jdbc.datasource.init.ScriptUtils.executeSqlScript(
                org.springframework.jdbc.datasource.DataSourceUtils.getConnection(jdbc.getDataSource()), script);
        }
        jdbc.execute("insert into user_accounts values ('EMPLOYEE')");
        org.junit.jupiter.api.Assertions.assertEquals(2, jdbc.queryForObject(
            "select count(*) from user_accounts where role='EMPLOYEE'", Integer.class));
        org.junit.jupiter.api.Assertions.assertEquals(1, jdbc.queryForObject(
            "select count(*) from user_accounts where role='ADMIN'", Integer.class));
    }

    @Test void adminCanProvisionOnlyOnce() throws Exception {
        accounts.save(new UserAccount("provisioner",encoder.encode("secret"),Role.ADMIN,true,null));
        var session = login("provisioner","secret");
        var employee = employees.save(new com.teamflow.employee.entity.Employee(
            "Provision","provision@example.org","QA",java.math.BigDecimal.TEN));
        String url = "/api/admin/employees/" + employee.getId() + "/account";
        String body = "{\"initialPassword\":\"initial-secret\"}";
        mvc.perform(post(url).session(session).with(csrf()).contentType("application/json").content(body))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.accountId").isNumber());
        mvc.perform(post(url).session(session).with(csrf()).contentType("application/json").content(body))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.message").value(
                "This employee already has a login. Refresh Accounts to see its status."));
        mvc.perform(get("/api/admin/accounts").session(session))
            .andExpect(status().isOk()).andExpect(jsonPath("$[*].passwordHash").doesNotExist());
        employeeService.deleteEmployeeById(employee.getId());
    }

    @Test void browserTokenAndSessionRotation() throws Exception {
        accounts.save(new UserAccount("browser",encoder.encode("browser-test"),Role.ADMIN,true,null));
        var result=mvc.perform(get("/api/auth/csrf")).andReturn();
        var original=(MockHttpSession)result.getRequest().getSession(false);
        var json=new tools.jackson.databind.ObjectMapper().readTree(result.getResponse().getContentAsString());
        var login=mvc.perform(post("/api/auth/login").session(original)
                .header(json.get("headerName").asString(),json.get("token").asString())
                .contentType("application/json").content("{\"username\":\"browser\",\"password\":\"browser-test\"}"))
                .andExpect(status().isOk()).andReturn();
        org.junit.jupiter.api.Assertions.assertTrue(original.isInvalid());
        var session=(MockHttpSession)login.getRequest().getSession(false);
        mvc.perform(get("/api/projects/search").session(session)).andExpect(status().isOk());
        mvc.perform(post("/api/auth/logout").session(session)).andExpect(status().isForbidden());
    }
}
