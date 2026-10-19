package com.resqpaw.account;

import org.junit.jupiter.api.Test;
import org.springframework.boot.ApplicationArguments;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SuperAdminAccountInitializerTest {

    private final AccountRepository accountRepository = mock(AccountRepository.class);
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final ApplicationArguments arguments = mock(ApplicationArguments.class);

    @Test
    void createsSuperadminWithNormalizedEmailAndHashedPassword() {
        when(accountRepository.findByEmail("admin@example.com")).thenReturn(Optional.empty());
        when(accountRepository.saveAndFlush(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        initializer(" Admin@Example.com ", "a-long-superadmin-password").run(arguments);

        org.mockito.ArgumentCaptor<Account> accountCaptor =
                org.mockito.ArgumentCaptor.forClass(Account.class);
        verify(accountRepository).saveAndFlush(accountCaptor.capture());
        Account account = accountCaptor.getValue();
        assertThat(account.getEmail()).isEqualTo("admin@example.com");
        assertThat(account.getRole()).isEqualTo(AccountRole.SUPERADMIN);
        assertThat(passwordEncoder.matches("a-long-superadmin-password", account.getPasswordHash())).isTrue();
    }

    @Test
    void doesNotPromoteAnExistingUser() {
        Account existingUser = new Account(
                "User", "admin@example.com", passwordEncoder.encode("a-user-password"), AccountRole.USER);
        when(accountRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(existingUser));

        assertThatThrownBy(() -> initializer("admin@example.com", "a-long-superadmin-password").run(arguments))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("was not promoted");

        verify(accountRepository, never()).saveAndFlush(any(Account.class));
        assertThat(existingUser.getRole()).isEqualTo(AccountRole.USER);
    }

    @Test
    void failsWhenOnlyOneBootstrapSettingIsConfigured() {
        assertThatThrownBy(() -> initializer("admin@example.com", "").run(arguments))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Set both SUPERADMIN_EMAIL and SUPERADMIN_PASSWORD");
    }

    private SuperAdminAccountInitializer initializer(String email, String password) {
        return new SuperAdminAccountInitializer(accountRepository, passwordEncoder, email, password);
    }
}
