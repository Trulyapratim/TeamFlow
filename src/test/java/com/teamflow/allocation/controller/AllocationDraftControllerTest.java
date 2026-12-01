
package com.teamflow.allocation.controller;

import com.teamflow.allocation.dto.AllocationDraftResponse;
import com.teamflow.allocation.service.AllocationDraftService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.teamflow.allocation.dto.AllocationDraftRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertNull;

import org.springframework.mock.web.MockHttpSession;
import static org.mockito.Mockito.*;
import org.springframework.http.MediaType;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AllocationDraftControllerTest {

    private MockMvc mockMvc;
    private AllocationDraftService allocationDraftService;

    @BeforeEach
    void setUp() {

        // Service ka fake object banao
        allocationDraftService =
                mock(AllocationDraftService.class);

        // Real controller ko mocked service do
        AllocationDraftController controller =
                new AllocationDraftController(
                        allocationDraftService
                );

        // Controller ko HTTP testing ke liye configure karo
        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .build();
    }


    @Test
    void createDraft_validRequest_storesDraftInSessionAndReturnsOk()
            throws Exception {

        // ARRANGE
        MockHttpSession session = new MockHttpSession();

        String json = """
            {
                "employeeId": 10,
                "projectIds": [3, 5]
            }
            """;

        // ACT + ASSERT

        mockMvc.perform(
                        post("/api/admin/allocation/draft")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                                .session(session)
                )
                .andExpect(status().isOk())
                .andExpect(request().sessionAttribute(
                        "TEAMFLOW_ALLOCATION_DRAFT",
                        new AllocationDraftResponse(
                                10L,
                                List.of(3L, 5L)
                        )
                ));

// Verify service validation was called
        verify(allocationDraftService)
                .validateReferences(any(AllocationDraftRequest.class));

    }

    @Test
    void createDraft_invalidRequest_preservesExistingDraft()
            throws Exception {

        // ARRANGE
        MockHttpSession session = new MockHttpSession();

        AllocationDraftResponse existingDraft =
                new AllocationDraftResponse(
                        10L,
                        List.of(3L, 5L)
                );

        session.setAttribute(
                "TEAMFLOW_ALLOCATION_DRAFT",
                existingDraft
        );

        String json = """
            {
                "employeeId": 10,
                "projectIds": []
            }
            """;

        mockMvc.perform(
                post("/api/admin/allocation/draft")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
                        .session(session)
        ).andExpect(status().isBadRequest())
                .andExpect(request().sessionAttribute(
                "TEAMFLOW_ALLOCATION_DRAFT",
                existingDraft
                ));

        verifyNoInteractions(allocationDraftService);
    }



    @Test
    void getDraft_existingSession_returnsSavedDraft()
            throws Exception {

        // ARRANGE: Create a mock session
        MockHttpSession session = new MockHttpSession();

        // Create an existing valid draft
        AllocationDraftResponse existingDraft =
                new AllocationDraftResponse(
                        10L,
                        List.of(3L, 5L)
                );

        // Store draft in the session
        session.setAttribute(
                "TEAMFLOW_ALLOCATION_DRAFT",
                existingDraft
        );

        // ACT + ASSERT: Retrieve draft from session
        mockMvc.perform(
                        get("/api/admin/allocation/draft")
                                .session(session)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeId").value(10))
                .andExpect(jsonPath("$.projectIds[0]").value(3))
                .andExpect(jsonPath("$.projectIds[1]").value(5));

        // GET should not call the validation service
        verifyNoInteractions(allocationDraftService);
    }

    @Test
    void getDraft_missingSessionDraft_returnsNotFound() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(get("/api/admin/allocation/draft")
                        .session(session))
                .andExpect(status().isNotFound());

        verifyNoInteractions(allocationDraftService);
    }


    @Test
    void deleteDraft_existingDraft_removesFromSession()
            throws Exception {

        // ARRANGE: Create session with an existing draft
        MockHttpSession session = new MockHttpSession();

        AllocationDraftResponse existingDraft =
                new AllocationDraftResponse(
                        10L,
                        List.of(3L, 5L)
                );

        session.setAttribute(
                "TEAMFLOW_ALLOCATION_DRAFT",
                existingDraft
        );

        // ACT: Send DELETE request using MockMvc
        mockMvc.perform(delete("/api/admin/allocation/draft")
                        .session(session))
                // ASSERT 1: HTTP 204 No Content
                .andExpect(status().isNoContent());

// ASSERT 2: Draft no longer exists in session
        assertNull(session.getAttribute("TEAMFLOW_ALLOCATION_DRAFT"));

// ASSERT 3: No service interactions
        verifyNoInteractions(allocationDraftService);
    }


    @Test
    void deleteDraft_missingDraft_returnsNoContent()
            throws Exception {

        // ARRANGE: Empty session
        MockHttpSession session = new MockHttpSession();

        // ACT: Send DELETE request with empty session
        mockMvc.perform(delete("/api/admin/allocation/draft")
                        .session(session))
                // ASSERT 1: HTTP 204 No Content
                .andExpect(status().isNoContent());
        // ASSERT: Verify service was not called
        verifyNoInteractions(allocationDraftService);
    }
}
