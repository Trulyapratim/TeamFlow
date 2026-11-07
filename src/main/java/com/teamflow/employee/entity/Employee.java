package com.teamflow.employee.entity;

import com.teamflow.project.entity.Project;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "employees")
public class Employee {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String  name;
    @Column(nullable = false, unique = true)
    private String email;
    @Column(nullable = false)
    private String designation;
    @Column(nullable = false,
            precision = 12, scale = 2)
    private BigDecimal salary;

    @ManyToMany(mappedBy = "employees", fetch = FetchType.LAZY)
    private Set<Project> projects = new HashSet<>();

    protected Employee(){

    }

    public Employee(String name, String email, String designation, BigDecimal salary) {
        this.name = name;
        this.email = email;
        this.designation = designation;
        this.salary = salary;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    public BigDecimal getSalary() {
        return salary;
    }



    public Set<Project> getProjects() {
        return projects;
    }

    public void setSalary(BigDecimal salary) {
        this.salary = salary;
    }

    // Bi-directional Helper method

    public void addProject(Project project) {
        project.addEmployee(this);
    }

    public void removeProject(Project project) {
        project.removeEmployee(this);
    }

    @Override
    public String toString() {
        return "Employee{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", email='" + email + '\'' +
                ", designation='" + designation + '\'' +
                ", salary=" + salary +
                '}';
    }
}
