package com.teamflow.employee.service;

import com.teamflow.employee.dto.EmployeeUpdateRequest;
import com.teamflow.employee.repository.EmployeeRepository;
import com.teamflow.employee.dto.EmployeeCreateRequest;
import com.teamflow.employee.dto.EmployeeResponse;
import com.teamflow.employee.entity.Employee;

import com.teamflow.project.entity.Project;
import com.teamflow.project.entity.ProjectStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

class EmployeeServiceTest {
    @Test
    void createEmployee_shouldSaveEmployeeAndReturnResponse() {

        // Arrange
        // 1. Create a mock repository
        EmployeeRepository employeeRepository =
                mock(EmployeeRepository.class);

        // 2. Inject the mock into EmployeeService
        EmployeeService employeeService =
                new EmployeeService(employeeRepository, org.mockito.Mockito.mock(com.teamflow.auth.repository.UserAccountRepository.class));

        // 3. Prepare the incoming request
        EmployeeCreateRequest request =
                new EmployeeCreateRequest(
                        "Aman",
                        "aman@example.com",
                        "Developer",
                        new BigDecimal("50000.00")
                );

        // 4. Prepare the employee that repository will return
        Employee savedEmployee =
                new Employee(
                        "Aman",
                        "aman@example.com",
                        "Developer",
                        new BigDecimal("50000.00")
                );

        savedEmployee.setId(1L);

        // 5. Tell Mockito what save() should return
        when(employeeRepository.save(any(Employee.class)))
                .thenReturn(savedEmployee);


        // Act
        EmployeeResponse response =
                employeeService.createEmployee(request);

        // Assert

        // Verify the returned employee information
        assertEquals(1L, response.id());
        assertEquals("Aman", response.name());
        assertEquals("aman@example.com", response.email());
        assertEquals("Developer", response.designation());
        assertEquals(new BigDecimal("50000.00"), response.salary());

        // Verify repository interaction
        verify(employeeRepository, times(1))
                .save(any(Employee.class));

    };

    @Test
    void getAllEmployees_shouldReturnEmployeeResponses(){
        // Arrange
        EmployeeRepository employeeRepository = mock(EmployeeRepository.class);
        EmployeeService employeeService = new EmployeeService(employeeRepository, org.mockito.Mockito.mock(com.teamflow.auth.repository.UserAccountRepository.class));

        Employee employee1 = new Employee(
                "Aman",
                "aman@example.com",
                "Developer",
                new BigDecimal("5000000")
        );
        employee1.setId(1L);

        Employee employee2 = new Employee(
                "Rimjhim",
                "rimjhim@example.com",
                "Chartered Accounted",
                new BigDecimal("3000000")
        );
        employee2.setId(2L); // FIX 1: Changed employee1 to employee2

        // FIX 2: Tell Mockito what to return when findAll() is called
        when(employeeRepository.findAll()).thenReturn(List.of(employee1, employee2));

        // Act
        List<EmployeeResponse> responses = employeeService.getAllEmployees();

        // Assert
        assertEquals(2, responses.size());
        assertEquals("Aman", responses.get(0).name());
        assertEquals("rimjhim@example.com", responses.get(1).email()); // FIX 3: Changed "rahul" to "rimjhim"

        verify(employeeRepository, times(1)).findAll();
    }



    @Test
    void getEmployeeById_shouldReturnEmployeeWhenFound() {

        // Arrange
        EmployeeRepository repository = mock(EmployeeRepository.class);
        EmployeeService service = new EmployeeService(repository, org.mockito.Mockito.mock(com.teamflow.auth.repository.UserAccountRepository.class));

        Employee employee = new Employee(
                "Aman",
                "aman@example.com",
                "Developer",
                new BigDecimal("50000.00")
        );
        employee.setId(1L);

        when(repository.findById(1L))
                .thenReturn(Optional.of(employee));

        // Act
        Optional<EmployeeResponse> result =
                service.getEmployeeById(1L);

        // Assert
        assertTrue(result.isPresent());
        assertEquals("Aman", result.get().name());
        assertEquals(1L, result.get().id());

        verify(repository).findById(1L);
    }

    @Test
    void getEmployeeById_shouldReturnEmptyWhenNotFound() {

        // Arrange
        EmployeeRepository repository = mock(EmployeeRepository.class);
        EmployeeService service = new EmployeeService(repository, org.mockito.Mockito.mock(com.teamflow.auth.repository.UserAccountRepository.class));

        when(repository.findById(99L))
                .thenReturn(Optional.empty());

        // Act
        Optional<EmployeeResponse> result =
                service.getEmployeeById(99L);

        // Assert
        assertTrue(result.isEmpty());

        verify(repository).findById(99L);
    }




    @Test
    void updateEmployee_shouldUpdateEmployeeWhenFound() {

        // Arrange
        EmployeeRepository repository = mock(EmployeeRepository.class);
        EmployeeService service = new EmployeeService(repository, org.mockito.Mockito.mock(com.teamflow.auth.repository.UserAccountRepository.class));

        Employee employee = new Employee(
                "Aman",
                "aman@example.com",
                "Developer",
                new BigDecimal("50000.00")
        );
        employee.setId(1L);

        EmployeeUpdateRequest request = new EmployeeUpdateRequest(
                "Aman Sharma",
                "aman.sharma@example.com",
                "Senior Developer",
                new BigDecimal("70000.00")
        );

        when(repository.findById(1L))
                .thenReturn(Optional.of(employee));

        when(repository.save(any(Employee.class)))
                .thenReturn(employee);

        // Act
        Optional<EmployeeResponse> result =
                service.updateEmployee(1L, request);

        // Assert
        assertTrue(result.isPresent());
        assertEquals("Aman Sharma", result.get().name());
        assertEquals("aman.sharma@example.com", result.get().email());
        assertEquals("Senior Developer", result.get().designation());
        assertEquals(new BigDecimal("70000.00"), result.get().salary());

        verify(repository).findById(1L);
        verify(repository).save(any(Employee.class));
    }

    @Test
    void updateEmployee_shouldReturnEmptyWhenNotFound() {

        // Arrange
        EmployeeRepository repository = mock(EmployeeRepository.class);
        EmployeeService service = new EmployeeService(repository, org.mockito.Mockito.mock(com.teamflow.auth.repository.UserAccountRepository.class));

        EmployeeUpdateRequest request = new EmployeeUpdateRequest(
                "Aman",
                "aman@example.com",
                "Developer",
                new BigDecimal("50000.00")
        );

        when(repository.findById(99L))
                .thenReturn(Optional.empty());

        // Act
        Optional<EmployeeResponse> result =
                service.updateEmployee(99L, request);

        // Assert
        assertTrue(result.isEmpty());

        verify(repository).findById(99L);
        verify(repository, never()).save(any(Employee.class));
    }

    @Test
    void deleteEmployee_shouldRemoveAssociationsAndDeleteEmployee() {

        EmployeeRepository repository = mock(EmployeeRepository.class);
        EmployeeService service = new EmployeeService(repository, org.mockito.Mockito.mock(com.teamflow.auth.repository.UserAccountRepository.class));

        Employee employee = new Employee(
                "Aman",
                "aman@example.com",
                "Developer",
                new BigDecimal("50000.00")
        );
        employee.setId(1L);

        Project project = new Project(
                "Test Project",
                "TeamFlow",
                LocalDate.now(),
                new BigDecimal("10000.00"),
                2,
                ProjectStatus.PLANNED
        );

        project.addEmployee(employee);

        when(repository.findById(1L))
                .thenReturn(Optional.of(employee));

        boolean result = service.deleteEmployeeById(1L);

        assertTrue(result);
        assertTrue(project.getEmployees().isEmpty());
        assertTrue(employee.getProjects().isEmpty());

        verify(repository).delete(employee);
    }

    @Test
    void deleteEmployee_shouldReturnFalseWhenNotFound() {

        EmployeeRepository repository = mock(EmployeeRepository.class);
        EmployeeService service = new EmployeeService(repository, org.mockito.Mockito.mock(com.teamflow.auth.repository.UserAccountRepository.class));

        when(repository.findById(99L))
                .thenReturn(Optional.empty());

        boolean result = service.deleteEmployeeById(99L);

        assertFalse(result);

        verify(repository).findById(99L);
        verify(repository, never()).delete(any(Employee.class));
    }

}