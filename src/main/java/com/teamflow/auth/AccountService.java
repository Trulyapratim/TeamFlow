package com.teamflow.auth;

import com.teamflow.auth.model.*;
import com.teamflow.auth.repository.UserAccountRepository;
import com.teamflow.employee.repository.EmployeeRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;
import java.nio.charset.StandardCharsets;

@Service
@Transactional
public class AccountService {
    private final UserAccountRepository accounts;
    private final EmployeeRepository employees;
    private final BCryptPasswordEncoder encoder;

    public AccountService(UserAccountRepository accounts,EmployeeRepository employees,BCryptPasswordEncoder encoder){
        this.accounts=accounts;
        this.employees=employees;
        this.encoder=encoder;
    }

    private String hash(String password){
        if(password==null || password.isBlank() || password.length()<12 ||
                password.getBytes(StandardCharsets.UTF_8).length>72) throw new IllegalArgumentException();
        return encoder.encode(password);
    }

    public void bootstrap(String name,String password){
        if(name.isBlank()) throw new IllegalArgumentException();
        if(!accounts.existsByRole(Role.ADMIN)){
            accounts.save(new UserAccount(name.strip().toLowerCase(Locale.ROOT),hash(password),Role.ADMIN,true,null));
        }
    }

    public Long provision(Long id,String password){
        var employee=employees.findById(id).orElseThrow();
        var account=new UserAccount(employee.getEmail().strip().toLowerCase(Locale.ROOT),
                hash(password),Role.EMPLOYEE,true,employee);
        account.changePassword(account.getPasswordHash(),true);
        return accounts.saveAndFlush(account).getId();
    }

    public void status(Long id,String caller,boolean enabled){
        var account=accounts.findById(id).orElseThrow();
        if(account.getUsername().equals(caller) && !enabled) throw new IllegalArgumentException();
        if(account.isEnabled()!=enabled) account.setEnabled(enabled);
    }

    public void change(String name,String current,String replacement){
        var account=accounts.findByUsername(name).orElseThrow();
        if(current==null || current.equals(replacement) || !encoder.matches(current,account.getPasswordHash()))
            throw new IllegalArgumentException();
        account.changePassword(hash(replacement),false);
    }
}
