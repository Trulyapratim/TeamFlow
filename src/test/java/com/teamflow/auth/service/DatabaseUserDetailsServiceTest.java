
package com.teamflow.auth.service;

import com.teamflow.auth.repository.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatabaseUserDetailsServiceTest {

    @Mock
    private UserAccountRepository userAccountRepository;

    @InjectMocks
    private DatabaseUserDetailsService databaseUserDetailsService;

    @Test
    void loadUserByUsername_shouldThrowWhenUserNotFound() {

        when(userAccountRepository.findByUsername("unknown"))
                .thenReturn(Optional.empty());

        assertThrows(
                UsernameNotFoundException.class,
                () -> databaseUserDetailsService.loadUserByUsername("unknown")
        );
    }

    @Test void mapsDisabledEmployee() {
        var account = new com.teamflow.auth.model.UserAccount("user","hash",
                com.teamflow.auth.model.Role.EMPLOYEE,false,null);
        when(userAccountRepository.findByUsername("user")).thenReturn(Optional.of(account));
        var details = databaseUserDetailsService.loadUserByUsername("user");
        org.junit.jupiter.api.Assertions.assertFalse(details.isEnabled());
        org.junit.jupiter.api.Assertions.assertEquals("[ROLE_EMPLOYEE]", details.getAuthorities().toString());
    }
}
