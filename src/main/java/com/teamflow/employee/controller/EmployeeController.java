package com.teamflow.employee.controller;

import com.teamflow.employee.dto.EmployeeCreateRequest;
import com.teamflow.employee.dto.EmployeeResponse;
import com.teamflow.employee.dto.EmployeeUpdateRequest;
import com.teamflow.employee.entity.Employee;
import com.teamflow.employee.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {
    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService){
        this.employeeService = employeeService;
    }

    @PostMapping
    public ResponseEntity<EmployeeResponse> createEmployee(
            @Valid @RequestBody EmployeeCreateRequest request
    ){
        EmployeeResponse response = employeeService.createEmployee(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // to get all employees
    // ResponseEntity is a Spring Boot class that represents the entire HTTP response sent back to the client (like a web browser or Postman).
    @GetMapping
    public ResponseEntity<List<EmployeeResponse>> getAllEmployees(){
        List<EmployeeResponse> employees = employeeService.getAllEmployees();
        return ResponseEntity.ok(employees);
    }

    //.map(employee -> ResponseEntity.ok(employee)): If the Optional contains an employee, map() transforms it into a ResponseEntity with an HTTP 200 OK status.
    @GetMapping("/{id}")
    public ResponseEntity<EmployeeResponse> getEmployeeById(@PathVariable Long id) {
        return employeeService.getEmployeeById(id)
                .map(employee -> ResponseEntity.ok(employee))
                .orElse(ResponseEntity.notFound().build());
    }

    // to update the data
    @PutMapping("/{id}")
    public ResponseEntity<EmployeeResponse> updateEmployeeById(
            @PathVariable("id") Long id,
            @Valid @RequestBody EmployeeUpdateRequest request) {

        return employeeService.updateEmployee(id, request)
                .map(employee -> ResponseEntity.ok(employee))
                .orElse(ResponseEntity.notFound().build());
    }

    // To delete an employee from database
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEmployeeById(@PathVariable Long id) {
        boolean isDeleted = employeeService.deleteEmployeeById(id);

        if (isDeleted) {
            return ResponseEntity.noContent().build(); // Returns 204 No Content
        } else {
            return ResponseEntity.notFound().build(); // Returns 404 Not Found
        }
    }
}
