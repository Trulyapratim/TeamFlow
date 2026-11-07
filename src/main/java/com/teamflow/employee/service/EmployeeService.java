package com.teamflow.employee.service;

import com.teamflow.employee.dto.EmployeeCreateRequest;
import com.teamflow.employee.dto.EmployeeResponse;
import com.teamflow.employee.dto.EmployeeUpdateRequest;
import com.teamflow.employee.entity.Employee;
import com.teamflow.employee.repository.EmployeeRepository;
import com.teamflow.project.entity.Project;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;

    public EmployeeService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }
    // creating employee by passing request
    public EmployeeResponse createEmployee(EmployeeCreateRequest request) {

        Employee employee = new Employee(
                request.name(),
                request.email(),
                request.designation(),
                request.salary()
        );
    // saving the employee into the database
        Employee savedEmployee = employeeRepository.save(employee);
    // returning the employee
        return new EmployeeResponse(
                savedEmployee.getId(),
                savedEmployee.getName(),
                savedEmployee.getEmail(),
                savedEmployee.getDesignation(),
                savedEmployee.getSalary()
        );
    }
// Getting all the employees as a list
    public List<EmployeeResponse> getAllEmployees() {

        List<Employee> employees = employeeRepository.findAll();

        return employees.stream()
                .map(emp -> new EmployeeResponse(
                        emp.getId(),
                        emp.getName(),
                        emp.getEmail(),
                        emp.getDesignation(),
                        emp.getSalary()
                ))
                .toList();
    }

    // finding employees using findById method
    public Optional<EmployeeResponse> getEmployeeById(Long id) {

        return employeeRepository.findById(id)
                .map(employee -> new EmployeeResponse(
                        employee.getId(),
                        employee.getName(),
                        employee.getEmail(),
                        employee.getDesignation(),
                        employee.getSalary()
                ));
    }

    // update Employee
    public Optional<EmployeeResponse> updateEmployee(Long id, EmployeeUpdateRequest request) {
        return employeeRepository.findById(id).map(existingEmployee -> {
            // Step 1: Update the fields using setters
            existingEmployee.setName(request.name());
            existingEmployee.setEmail(request.email());
            existingEmployee.setDesignation(request.designation());
            existingEmployee.setSalary(request.salary());

            // Step 2: Save the updated employee entity
            Employee savedEmployee = employeeRepository.save(existingEmployee);

            // Step 3: Convert the saved employee into an EmployeeResponse
            return new EmployeeResponse(
                    savedEmployee.getId(),
                    savedEmployee.getName(),
                    savedEmployee.getEmail(),
                    savedEmployee.getDesignation(),
                    savedEmployee.getSalary()
            );
        });
    }

    // to delete the employee
    @Transactional
    public boolean deleteEmployeeById(Long id) {

        Employee employee = employeeRepository.findById(id)
                .orElse(null);

        if (employee == null) {
            return false;
        }

        for (Project project : employee.getProjects()) {
            project.getEmployees().remove(employee);
        }

        employee.getProjects().clear();

        employeeRepository.delete(employee);

        return true;
    }
}