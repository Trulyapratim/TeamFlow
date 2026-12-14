package com.teamflow.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder encoder(){return new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();}
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http)
        throws Exception{
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/admin/allocations/**")
                //requestMatchers("/api/admin/allocations/**") allocation के सभी endpoints को match करता है।
                .hasRole("ADMIN")
                        .requestMatchers("/api/employees", "/api/employees/**")
                        .hasRole("ADMIN")
                        .requestMatchers("/api/projects", "/api/projects/**")
                        .hasRole("ADMIN")
                .anyRequest()
                .authenticated()
                // anyRequest().authenticated() बाकी requests
                // के लिए कम से कम authenticated user होना जरूरी करता है।
                // बाकी admin routes की role restrictions हम अगले batches में जोड़ेंगे।
        );

        // http.build() configured filter chain बनाता है।
        return http.build();
    }
}
