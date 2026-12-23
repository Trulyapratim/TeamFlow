package com.teamflow.security;

import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@Configuration
public class SecurityConfig {
    @Bean BCryptPasswordEncoder encoder(){return new BCryptPasswordEncoder();}
    @Bean HttpSessionSecurityContextRepository contexts(){return new HttpSessionSecurityContextRepository();}

    public static void reject(HttpServletResponse response,int status) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        String error=status==401?"Unauthorized":"Forbidden";
        response.getWriter().write("{\"status\":"+status+",\"error\":\""+error+"\",\"message\":\""+error+"\",\"fieldErrors\":{}}");
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http.securityContext(c->c.securityContextRepository(contexts()))
            .requestCache(c->c.disable())
            .logout(c->c.disable())
            .exceptionHandling(c->c.authenticationEntryPoint((q,r,e)->reject(r,401))
                .accessDeniedHandler((q,r,e)->reject(r,403)))
            .authorizeHttpRequests(auth->auth
                .requestMatchers("/api/auth/csrf","/api/auth/login").permitAll()
                    .requestMatchers(
                            "/actuator/health",
                            "/actuator/health/**"
                    ).permitAll()
                .requestMatchers("/api/admin/**","/api/employees/**","/api/projects/**").hasRole("ADMIN")
                .requestMatchers("/api/employee/**").hasRole("EMPLOYEE")
                    .requestMatchers(
                            HttpMethod.GET,
                            "/",
                            "/index.html",
                            "/assets/**",
                            "/favicon.ico"
                    ).permitAll()
                .anyRequest().authenticated()).build();
    }
}
