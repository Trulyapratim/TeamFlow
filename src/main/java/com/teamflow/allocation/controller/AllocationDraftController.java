package com.teamflow.allocation.controller;

import com.teamflow.allocation.dto.AllocationConfirmationResponse;
import com.teamflow.allocation.dto.AllocationDraftRequest;
import com.teamflow.allocation.dto.AllocationDraftResponse;
import com.teamflow.allocation.dto.AllocationReviewResponse;
import com.teamflow.allocation.service.AllocationDraftService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/allocations")
public class AllocationDraftController {
    private final AllocationDraftService allocationDraftService;

    public AllocationDraftController(AllocationDraftService allocationDraftService) {
        this.allocationDraftService = allocationDraftService;
    }

    // @RequestBody maps JSON body to DTO; // @Valid runs bean validation, incl. custom rules;
    // ResponseEntity sets HTTP status and body


    @PostMapping("/draft")
    public ResponseEntity<AllocationDraftResponse> createDraft(
            @Valid @RequestBody AllocationDraftRequest request,
            HttpSession session
    ) {
        // 1. Database mein employee aur projects verify karo
        allocationDraftService.validateReferences(request);

        // 2. Valid IDs se draft response banao
        AllocationDraftResponse response = new AllocationDraftResponse(
                request.employeeId(),
                List.copyOf(request.projectIds())
        );

        // 3. Draft ko current user's HTTP session mein rakho
        session.setAttribute("TEAMFLOW_ALLOCATION_DRAFT", response);

        // 4. HTTP 200 OK ke saath response return karo
        return ResponseEntity.ok(response);
    }

    @GetMapping("/draft")
    public ResponseEntity<AllocationDraftResponse> getDraft(
            HttpSession session
    ) {
        Object attribute =
                session.getAttribute("TEAMFLOW_ALLOCATION_DRAFT");

        if (!(attribute instanceof AllocationDraftResponse draft)) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(draft);
    }

    @DeleteMapping("/draft")
    public ResponseEntity<Void> clearDraft(HttpSession session) {
        session.removeAttribute("TEAMFLOW_ALLOCATION_DRAFT");
        return ResponseEntity.noContent().build();
    }


    @GetMapping("/draft/review")
    public ResponseEntity<AllocationReviewResponse> reviewDraft(
            HttpSession session
    ) {

        Object attribute =
                session.getAttribute("TEAMFLOW_ALLOCATION_DRAFT");

        if (!(attribute instanceof AllocationDraftResponse draft)) {
            return ResponseEntity.notFound().build();
        }

        AllocationReviewResponse review =
                allocationDraftService.reviewDraft(draft);

        return ResponseEntity.ok(review);
    }



    @PostMapping("/confirm")
    public ResponseEntity<AllocationConfirmationResponse> confirmDraft(
            HttpSession session
    ) {

        // 1. Retrieve the draft from HTTP session
        Object attribute =
                session.getAttribute("TEAMFLOW_ALLOCATION_DRAFT");

        // 2. Reject confirmation if no draft exists
        if (!(attribute instanceof AllocationDraftResponse draft)) {
            return ResponseEntity.notFound().build();
        }

        // 3. Call transactional service
        // If it throws an exception, execution stops here.
        AllocationConfirmationResponse response =
                allocationDraftService.confirmDraft(draft);

        // 4. Clear draft ONLY after successful service return
        session.removeAttribute("TEAMFLOW_ALLOCATION_DRAFT");

        // 5. Return confirmation details
        return ResponseEntity.ok(response);
    }

}
