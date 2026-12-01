
package com.teamflow.allocation.controller;

import com.teamflow.allocation.dto.AllocationConfirmationResponse;
import com.teamflow.allocation.dto.AllocationDraftResponse;
import com.teamflow.allocation.dto.AllocationReviewResponse;
import com.teamflow.allocation.exception.AllocationConflictException;
import com.teamflow.allocation.service.AllocationDraftService;

import com.teamflow.common.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.teamflow.allocation.dto.AllocationDraftRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.springframework.mock.web.MockHttpSession;
import static org.mockito.Mockito.*;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.NoSuchElementException;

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
                .setControllerAdvice(new GlobalExceptionHandler())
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
                        post("/api/admin/allocations/draft")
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
                post("/api/admin/allocations/draft")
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
                        get("/api/admin/allocations/draft")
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

        mockMvc.perform(get("/api/admin/allocations/draft")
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
        mockMvc.perform(delete("/api/admin/allocations/draft")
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
        mockMvc.perform(delete("/api/admin/allocations/draft")
                        .session(session))
                // ASSERT 1: HTTP 204 No Content
                .andExpect(status().isNoContent());
        // ASSERT: Verify service was not called
        verifyNoInteractions(allocationDraftService);
    }


    @Test
    void createDraft_differentSessions_keepDraftsSeparate()
            throws Exception {

        // ARRANGE: Create two independent HTTP sessions
        MockHttpSession sessionA = new MockHttpSession();
        MockHttpSession sessionB = new MockHttpSession();

        // Request for Session A
        String jsonA = """
            {
                "employeeId": 10,
                "projectIds": [3, 5]
            }
            """;

        // Request for Session B
        String jsonB = """
            {
                "employeeId": 20,
                "projectIds": [7, 8]
            }
            """;

        // Expected drafts
        AllocationDraftResponse responseA =
                new AllocationDraftResponse(
                        10L,
                        List.of(3L, 5L)
                );

        AllocationDraftResponse responseB =
                new AllocationDraftResponse(
                        20L,
                        List.of(7L, 8L)
                );

        // ACT 1: Create draft in Session A
        mockMvc.perform(
                        post("/api/admin/allocations/draft")
                                .session(sessionA)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(jsonA)
                )
                .andExpect(status().isOk());

        // ACT 2: Create draft in Session B
        mockMvc.perform(
                        post("/api/admin/allocations/draft")
                                .session(sessionB)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(jsonB)
                )
                .andExpect(status().isOk());

        // ASSERT 1: Verify each session stores its own draft
        assertEquals(
                responseA,
                sessionA.getAttribute("TEAMFLOW_ALLOCATION_DRAFT")
        );

        assertEquals(
                responseB,
                sessionB.getAttribute("TEAMFLOW_ALLOCATION_DRAFT")
        );

        // ASSERT 2: GET from Session A returns only A's draft
        mockMvc.perform(
                        get("/api/admin/allocations/draft")
                                .session(sessionA)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeId").value(10))
                .andExpect(jsonPath("$.projectIds[0]").value(3))
                .andExpect(jsonPath("$.projectIds[1]").value(5));

        // ASSERT 3: GET from Session B returns only B's draft
        mockMvc.perform(
                        get("/api/admin/allocations/draft")
                                .session(sessionB)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeId").value(20))
                .andExpect(jsonPath("$.projectIds[0]").value(7))
                .andExpect(jsonPath("$.projectIds[1]").value(8));

        // ASSERT 4: Validation service called for both POST requests
        verify(allocationDraftService, times(2))
                .validateReferences(any(AllocationDraftRequest.class));
    }


    @Test
    void createDraft_missingEmployee_returnsNotFound()
            throws Exception {

        // ARRANGE: Valid JSON format, but employee doesn't exist
        MockHttpSession session = new MockHttpSession();

        String json = """
            {
                "employeeId": 999,
                "projectIds": [3, 5]
            }
            """;

        // Mocked service ko NoSuchElementException
        // throw karne ke liye configure karo
        doThrow(new NoSuchElementException("Employee not found"))
                .when(allocationDraftService)
                .validateReferences(any(AllocationDraftRequest.class));

        // ACT: POST /api/admin/allocations/draft
        mockMvc.perform(post("/api/admin/allocations/draft")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                // ASSERT 1: HTTP 404 Not Found
                .andExpect(status().isNotFound());

        // ASSERT 2: Session mein naya draft save na ho
        assertNull(session.getAttribute("TEAMFLOW_ALLOCATION_DRAFT"));
    }


    @Test
    void createDraft_missingEmployee_preservesExistingDraft()
            throws Exception {

        // ARRANGE: Session already contains a valid draft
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
                "employeeId": 999,
                "projectIds": [7, 8]
            }
            """;

        // Simulate missing employee
        doThrow(new NoSuchElementException("Employee not found: 999"))
                .when(allocationDraftService)
                .validateReferences(any(AllocationDraftRequest.class));

        // ACT + ASSERT
        mockMvc.perform(
                        post("/api/admin/allocations/draft")
                                .session(session)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                )
                .andExpect(status().isNotFound())
                .andExpect(request().sessionAttribute(
                        "TEAMFLOW_ALLOCATION_DRAFT",
                        existingDraft
                ));

        verify(allocationDraftService)
                .validateReferences(any(AllocationDraftRequest.class));
    }


    @Test
    void createDraft_missingProject_returnsNotFound()
            throws Exception {

        // ARRANGE
        MockHttpSession session = new MockHttpSession();

        String json = """
            {
                "employeeId": 10,
                "projectIds": [3, 999]
            }
            """;

        // Simulate missing project
        doThrow(new NoSuchElementException("Project not found: 999"))
                .when(allocationDraftService)
                .validateReferences(any(AllocationDraftRequest.class));

        // ACT + ASSERT
        mockMvc.perform(
                        post("/api/admin/allocations/draft")
                                .session(session)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                )
                .andExpect(status().isNotFound());

        // Failed request must not save a draft
        assertNull(
                session.getAttribute("TEAMFLOW_ALLOCATION_DRAFT")
        );

        verify(allocationDraftService)
                .validateReferences(any(AllocationDraftRequest.class));
    }


    @Test
    void reviewDraft_existingDraft_returnsReviewResponse()
            throws Exception {

        MockHttpSession session = new MockHttpSession();

        AllocationDraftResponse draft =
                new AllocationDraftResponse(
                        10L,
                        List.of(3L)
                );

        session.setAttribute(
                "TEAMFLOW_ALLOCATION_DRAFT",
                draft
        );

        AllocationReviewResponse review =
                new AllocationReviewResponse(
                        new AllocationReviewResponse.EmployeeSummary(
                                10L, "Aman"
                        ),
                        List.of(),
                        true,
                        List.of()
                );

        when(allocationDraftService.reviewDraft(draft))
                .thenReturn(review);

        mockMvc.perform(
                        get("/api/admin/allocations/draft/review")
                                .session(session)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employee.employeeId").value(10))
                .andExpect(jsonPath("$.employee.name").value("Aman"))
                .andExpect(jsonPath("$.canConfirm").value(true));

        verify(allocationDraftService).reviewDraft(draft);
    }


    @Test
    void confirmDraft_success_clearsSessionDraft()
            throws Exception {

        MockHttpSession session = new MockHttpSession();

        AllocationDraftResponse draft =
                new AllocationDraftResponse(
                        10L, List.of(3L, 5L)
                );

        session.setAttribute(
                "TEAMFLOW_ALLOCATION_DRAFT", draft
        );

        AllocationConfirmationResponse response =
                new AllocationConfirmationResponse(
                        10L,
                        "Aman",
                        List.of(
                                new AllocationConfirmationResponse
                                        .AssignedProjectSummary(3L, "Alpha"),
                                new AllocationConfirmationResponse
                                        .AssignedProjectSummary(5L, "Beta")
                        ),
                        2
                );

        when(allocationDraftService.confirmDraft(draft))
                .thenReturn(response);

        mockMvc.perform(
                        post("/api/admin/allocations/confirm")
                                .session(session)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeId").value(10))
                .andExpect(jsonPath("$.assignedCount").value(2))
                .andExpect(jsonPath("$.assignedProjects.length()").value(2));

        // Session should be cleared only after success
        assertNull(
                session.getAttribute("TEAMFLOW_ALLOCATION_DRAFT")
        );

        verify(allocationDraftService).confirmDraft(draft);
    }


    @Test
    void confirmDraft_conflict_preservesSessionDraft()
            throws Exception {

        MockHttpSession session = new MockHttpSession();

        AllocationDraftResponse draft =
                new AllocationDraftResponse(
                        10L, List.of(3L, 5L)
                );

        session.setAttribute(
                "TEAMFLOW_ALLOCATION_DRAFT", draft
        );

        when(allocationDraftService.confirmDraft(draft))
                .thenThrow(new AllocationConflictException(
                        "Project capacity reached: 5"
                ));

        mockMvc.perform(
                        post("/api/admin/allocations/confirm")
                                .session(session)
                )
                .andExpect(status().isConflict());

        // Failed confirmation must preserve the draft
        assertEquals(
                draft,
                session.getAttribute("TEAMFLOW_ALLOCATION_DRAFT")
        );

        verify(allocationDraftService).confirmDraft(draft);
    }


    @Test
    void confirmDraft_missingDraft_returnsNotFound()
            throws Exception {

        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(
                        post("/api/admin/allocations/confirm")
                                .session(session)
                )
                .andExpect(status().isNotFound());

        // No draft = no service invocation
        verifyNoInteractions(allocationDraftService);
    }


}
