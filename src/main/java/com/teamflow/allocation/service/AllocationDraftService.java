
package com.teamflow.allocation.service;

import com.teamflow.allocation.dto.AllocationDraftRequest;
import com.teamflow.employee.repository.EmployeeRepository;
import com.teamflow.project.repository.ProjectRepository;
import org.springframework.stereotype.Service;

import java.util.NoSuchElementException;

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
}
