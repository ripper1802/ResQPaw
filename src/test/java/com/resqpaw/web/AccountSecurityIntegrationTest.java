package com.resqpaw.web;

import com.resqpaw.account.Account;
import com.resqpaw.account.AccountRepository;
import com.resqpaw.account.AccountRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest(properties = "spring.datasource.url=jdbc:sqlite:./data/resqpaw-test.db")
@AutoConfigureMockMvc
class AccountSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${server.servlet.session.timeout}")
    private Duration sessionTimeout;

    @BeforeEach
    void clearAccounts() {
        accountRepository.deleteAll();
        accountRepository.save(new Account(
                "Admin", "admin@example.com", passwordEncoder.encode("a-strong-admin-password"),
                AccountRole.SUPERADMIN));
        accountRepository.save(new Account(
                "User", "user@example.com", passwordEncoder.encode("a-strong-user-password"),
                AccountRole.USER));
    }

    @Test
    void superadminLoginRedirectsToAdminDashboard() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "ADMIN@example.com")
                        .param("password", "a-strong-admin-password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));
    }

    @Test
    void userLoginRedirectsToUserDashboard() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "USER@example.com")
                        .param("password", "a-strong-user-password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/dashboard"));
    }

    @Test
    void usersCannotOpenSuperadminDashboard() throws Exception {
        mockMvc.perform(get("/admin/dashboard").with(user("user@example.com").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void userCanUpdateTheirProfileAndPassword() throws Exception {
        mockMvc.perform(post("/user/profile")
                        .with(user("user@example.com").roles("USER"))
                        .with(csrf())
                        .param("name", "Updated User")
                        .param("email", "updated@example.com")
                        .param("currentPassword", "a-strong-user-password")
                        .param("newPassword", "a-new-strong-password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/dashboard?updated=true"));

        Account updated = accountRepository.findByEmail("updated@example.com").orElseThrow();
        org.assertj.core.api.Assertions.assertThat(updated.getName()).isEqualTo("Updated User");
        org.assertj.core.api.Assertions.assertThat(
                passwordEncoder.matches("a-new-strong-password", updated.getPasswordHash())).isTrue();
    }

    @Test
    void loginPageRenders() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));
    }

    @Test
    void authenticatedSessionExpiresAfterThirtyMinutesOfInactivity() throws Exception {
        org.assertj.core.api.Assertions.assertThat(sessionTimeout).isEqualTo(Duration.ofMinutes(30));
    }
}
