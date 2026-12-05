package com.teamflow.security;

import com.teamflow.allocation.controller.AllocationDraftController;
import com.teamflow.allocation.service.AllocationDraftService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.context.annotation.Import;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

//@WebMvcTest: सिर्फ relevant MVC layer को Spring test context में load करता है। Spring Boot 4 में Spring Security का testing support भी auto-configure होता है।
//javadoc.io
//
//@MockitoBean: हमारे controller की AllocationDraftService dependency को mock से replace करता है।
//
//@WithMockUser(roles = "EMPLOYEE"): Test में एक fake authenticated employee बनाता है। यह real login या database account नहीं बनाता।
//
//
//MockMvc: Real HTTP server शुरू किए बिना HTTP request/response behavior test करता है।
//
@WebMvcTest(AllocationDraftController.class)
@Import(SecurityConfig.class)
class AllocationSecurityTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    AllocationDraftService allocationDraftService;

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void employeeCannotAccessAdminAllocation() throws Exception {

        mockMvc.perform(
                get("/api/admin/allocations/draft")
        ).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanReachAllocationEndpoint() throws Exception {

        // No draft exists, so controller should return 404
        mockMvc.perform(
                get("/api/admin/allocations/draft")
        ).andExpect(status().isNotFound());
    }

}