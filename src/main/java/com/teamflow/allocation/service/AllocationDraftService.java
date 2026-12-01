
package com.teamflow.allocation.service;

import com.teamflow.allocation.dto.AllocationConfirmationResponse;
import com.teamflow.allocation.dto.AllocationDraftRequest;
import com.teamflow.allocation.dto.AllocationDraftResponse;
import com.teamflow.allocation.dto.AllocationReviewResponse;
import com.teamflow.allocation.exception.AllocationConflictException;
import com.teamflow.employee.entity.Employee;
import com.teamflow.employee.repository.EmployeeRepository;
import com.teamflow.project.entity.Project;
import com.teamflow.project.entity.ProjectStatus;
import com.teamflow.project.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;

@Service
public class AllocationDraftService {

    private final EmployeeRepository employeeRepository;
    private final ProjectRepository projectRepository;

    public AllocationDraftService(
            EmployeeRepository employeeRepository,
            ProjectRepository projectRepository
    ) {
        this.employeeRepository = employeeRepository;
        this.projectRepository = projectRepository;
    }


    public void validateReferences(AllocationDraftRequest request) {

        Long employeeId = request.employeeId();

        boolean employeeExists =
                employeeRepository.existsById(employeeId);

        if (!employeeExists) {

            throw new NoSuchElementException(
                    "Employee not found: " + employeeId
            );
        }
        // to loop on list of project and find out each project exist or not
        for (Long projectId : request.projectIds()) {
            if (!projectRepository.existsById(projectId)) {
                throw new NoSuchElementException(
                        "Project not Found: " + projectId
                );
            }
        }
    }


    @Transactional(readOnly = true)
    public AllocationReviewResponse reviewDraft(
            AllocationDraftResponse draft
    ) {

        // 1. Fetch the employee
        Employee employee = employeeRepository.findById(
                draft.employeeId()
        ).orElseThrow(() -> new NoSuchElementException(
                "Employee not found: " + draft.employeeId()
        ));

        List<AllocationReviewResponse.ProjectAllocationReview>
                projectReviews = new ArrayList<>();

        List<String> allBlockingReasons = new ArrayList<>();

        // 2. Review every selected project
        for (Long projectId : draft.projectIds()) {

            Project project = projectRepository.findById(projectId)
                    .orElseThrow(() -> new NoSuchElementException(
                            "Project not found: " + projectId
                    ));

            List<String> reasons = new ArrayList<>();

            // 3. Calculate live team capacity
            Set<Employee> assignedEmployees = project.getEmployees();

            int currentTeamSize = assignedEmployees.size();
            int maxTeamSize = project.getMaxTeamSize();

            int remainingCapacity = maxTeamSize - currentTeamSize;

            // 4. Check project status
            if (project.getStatus() != ProjectStatus.ACTIVE
                    && project.getStatus() != ProjectStatus.PLANNED) {

                reasons.add("Project is not open for allocation");
            }

            // 5. Check whether employee is already assigned
            boolean alreadyAssigned = assignedEmployees.stream()
                    .anyMatch(assigned ->
                            assigned.getId() == draft.employeeId()
                    );

            if (alreadyAssigned) {
                reasons.add("Employee is already assigned");
            }

            // 6. Check available capacity
            if (remainingCapacity <= 0) {
                reasons.add("Project has no remaining capacity");
            }

            boolean eligible = reasons.isEmpty();

            // 7. Create individual project review
            projectReviews.add(
                    new AllocationReviewResponse.ProjectAllocationReview(
                            project.getId(),
                            project.getProjectName(),
                            project.getStatus(),
                            currentTeamSize,
                            maxTeamSize,
                            remainingCapacity,
                            alreadyAssigned,
                            eligible,
                            List.copyOf(reasons)
                    )
            );

            // 8. Collect reasons for overall confirmation
            for (String reason : reasons) {
                allBlockingReasons.add(
                        "Project " + projectId + ": " + reason
                );
            }
        }

        // 9. Every project must be eligible
        boolean canConfirm = allBlockingReasons.isEmpty();

        // 10. Return the complete review
        return new AllocationReviewResponse(
                new AllocationReviewResponse.EmployeeSummary(
                        draft.employeeId(),
                        employee.getName()
                ),
                List.copyOf(projectReviews),
                canConfirm,
                List.copyOf(allBlockingReasons)
        );
    }


    @Transactional
    public AllocationConfirmationResponse confirmDraft(
            AllocationDraftResponse draft
    ) {

        // 1. Fetch the employee again
        Employee employee = employeeRepository.findById(
                draft.employeeId()
        ).orElseThrow(() -> new NoSuchElementException(
                "Employee not found: " + draft.employeeId()
        ));

        // 2. Sort project IDs to reduce deadlock risk
        List<Long> sortedProjectIds = draft.projectIds()
                .stream()
                .sorted()
                .toList();

        List<Project> lockedProjects = new ArrayList<>();

        // 3. Lock ALL projects before checking business rules
        for (Long projectId : sortedProjectIds) {

            Project project = projectRepository
                    .findByIdForUpdate(projectId)
                    .orElseThrow(() -> new NoSuchElementException(
                            "Project not found: " + projectId
                    ));

            lockedProjects.add(project);
        }

        // 4. Validate ALL projects before making changes
        for (Project project : lockedProjects) {

            // Rule A: Only ACTIVE and PLANNED projects
            if (project.getStatus() != ProjectStatus.ACTIVE
                    && project.getStatus() != ProjectStatus.PLANNED) {

                throw new AllocationConflictException(
                        "Cannot allocate to completed project: "
                                + project.getId()
                );
            }

            // Rule B: Employee must not already be assigned
            boolean alreadyAssigned = project.getEmployees()
                    .stream()
                    .anyMatch(existing ->
                            existing.getId() == employee.getId()
                    );

            if (alreadyAssigned) {
                throw new AllocationConflictException(
                        "Employee already assigned to project: "
                                + project.getId()
                );
            }

            // Rule C: Project must have available capacity
            if (project.getEmployees().size()
                    >= project.getMaxTeamSize()) {

                throw new AllocationConflictException(
                        "Project capacity reached: "
                                + project.getId()
                );
            }
        }

        // 5. Every project passed validation
        // Now modify owning-side JPA relationships
        List<AllocationConfirmationResponse.AssignedProjectSummary>
                assignedProjects = new ArrayList<>();

        for (Project project : lockedProjects) {

            project.addEmployee(employee);

            assignedProjects.add(
                    new AllocationConfirmationResponse.AssignedProjectSummary(
                            project.getId(),
                            project.getProjectName()
                    )
            );
        }

        // 6. JPA dirty checking persists managed relationships
        // when the transaction commits successfully

        return new AllocationConfirmationResponse(
                employee.getId(),
                employee.getName(),
                List.copyOf(assignedProjects),
                assignedProjects.size()
        );
    }

}
