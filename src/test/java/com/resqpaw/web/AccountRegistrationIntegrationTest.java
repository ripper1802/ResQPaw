package com.resqpaw.web;

import com.resqpaw.account.Account;
import com.resqpaw.account.AccountProfilePictureRepository;
import com.resqpaw.account.AccountRepository;
import com.resqpaw.account.AccountRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest(properties = "spring.datasource.url=jdbc:sqlite:./data/resqpaw-test.db")
@AutoConfigureMockMvc
class AccountRegistrationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private AccountProfilePictureRepository profilePictureRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void clearAccounts() {
        profilePictureRepository.deleteAll();
        accountRepository.deleteAll();
    }

    @Test
    void createsAccountWithNormalizedEmailAndHashedPassword() throws Exception {
        MvcResult registration = mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("name", "Taylor")
                        .param("email", "Taylor@Example.com")
                        .param("password", "my-safe-password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/dashboard"))
                .andReturn();

        Account account = accountRepository.findAll().get(0);
        assertThat(account.getEmail()).isEqualTo("taylor@example.com");
        assertThat(account.getRole()).isEqualTo(AccountRole.USER);
        assertThat(account.getPasswordHash()).isNotEqualTo("my-safe-password");
        assertThat(passwordEncoder.matches("my-safe-password", account.getPasswordHash())).isTrue();
        assertThat(account.getCreatedAt()).isNotNull();
        MockHttpSession session = (MockHttpSession) registration.getRequest().getSession(false);
        assertThat(session).isNotNull();
        mockMvc.perform(get("/user/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("user-dashboard"));
    }

    @Test
    void rejectsAnEmailThatAlreadyHasAnAccount() throws Exception {
        register("taylor@example.com");

        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("name", "Another Taylor")
                        .param("email", "TAYLOR@example.com")
                        .param("password", "another-safe-password"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("registrationForm", "email"));

        assertThat(accountRepository.count()).isEqualTo(1);
    }

    @Test
    void rejectsPasswordsThatWouldBeTruncatedByBcrypt() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("name", "Taylor")
                        .param("email", "taylor@example.com")
                        .param("password", "🐾".repeat(19)))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("registrationForm", "password"));

        assertThat(accountRepository.count()).isZero();
    }

    private void register(String email) throws Exception {
        mockMvc.perform(post("/register")
                .with(csrf())
                .param("name", "Taylor")
                .param("email", email)
                .param("password", "my-safe-password"));
    }
}
