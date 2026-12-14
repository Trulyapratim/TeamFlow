
package com.teamflow.auth.model;

import com.teamflow.employee.entity.Employee;
import jakarta.persistence.*;

@Entity
@Table(name = "user_accounts")
public class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false)
    private boolean enabled = false;


    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", unique = true)
    private Employee employee;


    protected UserAccount() {
    }


    public UserAccount(
            String username,
            String passwordHash,
            Role role,
            boolean enabled,
            Employee employee
    ) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.enabled = enabled;
        this.employee = employee;
    }

    public String getUsername() {
        return username;
    }

    public Role getRole() {
        return role;
    }

    @Column(nullable=false, columnDefinition="boolean default false")
    private boolean passwordChangeRequired;

    @Column(nullable=false, columnDefinition="bigint default 0")
    private long sessionVersion;

    public long getSessionVersion(){return sessionVersion;}
    public Long getId(){return id;}
    public Employee getEmployee(){return employee;}
    public String getPasswordHash(){return passwordHash;}
    public boolean isEnabled(){return enabled;}
    public boolean isPasswordChangeRequired(){return passwordChangeRequired;}
    public void setEnabled(boolean value){enabled=value; sessionVersion++;}
    public void rename(String value){username=value; sessionVersion++;}
    public void changePassword(String hash, boolean temporary){
        passwordHash=hash;
        passwordChangeRequired=temporary;
        sessionVersion++;
    }
}
