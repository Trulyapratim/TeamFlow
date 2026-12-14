package com.teamflow.auth;

import com.teamflow.auth.model.*;
import com.teamflow.auth.repository.UserAccountRepository;
import com.teamflow.auth.service.DatabaseUserDetailsService;
import com.teamflow.security.SecurityConfig;
import jakarta.servlet.http.*;
import org.springframework.security.authentication.*;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.*;

import java.util.Locale;

@RestController
@RequestMapping("/api/auth")
public class SessionController {
    private final UserAccountRepository accounts;
    private final DaoAuthenticationProvider provider;
    private final HttpSessionSecurityContextRepository contexts;

    public SessionController(UserAccountRepository accounts, DatabaseUserDetailsService users,
                             BCryptPasswordEncoder encoder, HttpSessionSecurityContextRepository contexts){
        this.accounts=accounts;
        this.contexts=contexts;
        provider=new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
    }

    record Login(String username,String password){
        @Override public String toString(){return "Login[redacted]";}
    }
    record Identity(String username,Role role,Long employeeId,boolean passwordChangeRequired){}
    private Identity identity(UserAccount a){
        return new Identity(a.getUsername(),a.getRole(),a.getEmployee()==null?null:a.getEmployee().getId(),
                a.isPasswordChangeRequired());
    }

    @GetMapping("/csrf") CsrfToken csrf(CsrfToken token){return token;}

    @PostMapping("/login")
    Identity login(@RequestBody Login login,HttpServletRequest req,HttpServletResponse res) throws java.io.IOException {
        String name=login.username()==null?"":login.username().strip().toLowerCase(Locale.ROOT);
        var account=accounts.findByUsername(name);
        try {
            var auth=provider.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(name,login.password()));
            var a=account.orElseThrow(()->new BadCredentialsException("Unknown"));
            if(req.getSession(false)!=null) req.getSession().invalidate();
            var session=req.getSession();
            session.setAttribute("version",a.getSessionVersion());
            session.setAttribute("account",a.getId());
            var context=SecurityContextHolder.createEmptyContext();
            if(auth instanceof CredentialsContainer credentials) credentials.eraseCredentials();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            contexts.saveContext(context,req,res);
            return identity(a);
        } catch(AuthenticationException ex){
            SecurityConfig.reject(res,401);
            return null;
        }
    }

    @GetMapping("/me") Identity me(Authentication auth){
        return identity(accounts.findByUsername(auth.getName()).orElseThrow());
    }

    @PostMapping("/logout")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    void logout(HttpServletRequest request){
        request.getSession().invalidate();
        SecurityContextHolder.clearContext();
    }

    @org.springframework.context.annotation.Bean org.springframework.web.servlet.config.annotation.WebMvcConfigurer sessionGuard(){ return new org.springframework.web.servlet.config.annotation.WebMvcConfigurer(){
    @Override public void addInterceptors(org.springframework.web.servlet.config.annotation.InterceptorRegistry registry){
        registry.addInterceptor(new HandlerInterceptor(){
            @Override public boolean preHandle(HttpServletRequest req,HttpServletResponse res,Object handler)
                    throws java.io.IOException {
                var session=req.getSession(false);
                if(session==null || session.getAttribute("account")==null) return true;
                var a=accounts.findById((Long)session.getAttribute("account")).orElse(null);
                if(a==null || !a.isEnabled() || !Long.valueOf(a.getSessionVersion()).equals(session.getAttribute("version"))){
                    session.invalidate();
                    SecurityConfig.reject(res,401);
                    return false;
                }
                if(a.isPasswordChangeRequired() && !req.getRequestURI().substring(req.getContextPath().length()).matches("/api/auth/(csrf|me|change-password|logout)")){
                    SecurityConfig.reject(res,403);
                    return false;
                }
                return true;
            }
        }).addPathPatterns("/api/**");
    }};
    }
}
