package com.resqpaw.web;

import com.resqpaw.account.Account;
import com.resqpaw.account.AccountProfilePicture;
import com.resqpaw.account.AccountProfilePictureRepository;
import com.resqpaw.account.AccountRepository;
import com.resqpaw.account.AccountRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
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
    private AccountProfilePictureRepository profilePictureRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${server.servlet.session.timeout}")
    private Duration sessionTimeout;

    @BeforeEach
    void clearAccounts() {
        profilePictureRepository.deleteAll();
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
                .andExpect(redirectedUrl("/user/profile?updated=true"));

        Account updated = accountRepository.findByEmail("updated@example.com").orElseThrow();
        org.assertj.core.api.Assertions.assertThat(updated.getName()).isEqualTo("Updated User");
        org.assertj.core.api.Assertions.assertThat(
                passwordEncoder.matches("a-new-strong-password", updated.getPasswordHash())).isTrue();
    }

    @Test
    void citizenProfileCanBeEditedFromTheDashboard() throws Exception {
        mockMvc.perform(post("/user/profile")
                        .with(user("user@example.com").roles("USER"))
                        .with(csrf())
                        .param("name", "Dashboard User")
                        .param("email", "user@example.com")
                        .param("currentPassword", "a-strong-user-password")
                        .param("returnToUserDashboard", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/dashboard?editProfile=true"))
                .andExpect(flash().attribute("successMessage", "Your profile was updated."));

        assertThat(accountRepository.findByEmail("user@example.com").orElseThrow().getName())
                .isEqualTo("Dashboard User");
    }

    @Test
    void superadminCanEditTheirProfileFromTheDashboard() throws Exception {
        mockMvc.perform(get("/admin/dashboard")
                        .param("editProfile", "true")
                        .with(user("admin@example.com").roles("SUPERADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-dashboard"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("admin-profile-editor")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "name=\"returnToAdminDashboard\" value=\"true\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Change photo")));

        mockMvc.perform(post("/admin/profile")
                        .with(user("admin@example.com").roles("SUPERADMIN"))
                        .with(csrf())
                        .param("name", "Updated Administrator")
                        .param("email", "admin@example.com")
                        .param("currentPassword", "a-strong-admin-password")
                        .param("returnToAdminDashboard", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard?editProfile=true"))
                .andExpect(flash().attribute("successMessage", "Your profile was updated."));

        assertThat(accountRepository.findByEmail("admin@example.com").orElseThrow().getName())
                .isEqualTo("Updated Administrator");
    }

    @Test
    void invalidCitizenProfileUpdateKeepsTheDashboardEditorOpen() throws Exception {
        mockMvc.perform(post("/user/profile")
                        .with(user("user@example.com").roles("USER"))
                        .with(csrf())
                        .param("name", "Dashboard User")
                        .param("email", "user@example.com")
                        .param("currentPassword", "incorrect-password")
                        .param("returnToUserDashboard", "true"))
                .andExpect(status().isOk())
                .andExpect(view().name("user-dashboard"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("partner-profile-editor")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Your current password is incorrect.")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("citizen-sidebar-profile"))));
    }

    @Test
    void accountCanUploadItsOwnPictureAndAdministratorsCanViewAccountPictures() throws Exception {
        Account userAccount = accountRepository.findByEmail("user@example.com").orElseThrow();
        Account adminAccount = accountRepository.findByEmail("admin@example.com").orElseThrow();

        mockMvc.perform(get("/account/profile-picture/{id}", userAccount.getId())
                        .with(user("user@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/svg+xml"));

        MockMultipartFile picture = new MockMultipartFile(
                "picture", "avatar.png", "image/png", createPng());
        mockMvc.perform(multipart("/account/profile-picture")
                        .file(picture)
                        .with(user("user@example.com").roles("USER"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));

        AccountProfilePicture savedPicture = profilePictureRepository.findById(userAccount.getId()).orElseThrow();
        assertThat(savedPicture.getContentType()).isEqualTo("image/png");
        assertThat(ImageIO.read(new java.io.ByteArrayInputStream(savedPicture.getImageData())).getWidth()).isEqualTo(256);

        mockMvc.perform(multipart("/user/profile-picture")
                        .file(new MockMultipartFile("picture", "new-avatar.png", "image/png", createPng()))
                        .with(user("user@example.com").roles("USER"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/profile"));

        mockMvc.perform(get("/account/profile-picture/{id}", userAccount.getId())
                        .with(user("user@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(savedPicture.getImageData()));

        mockMvc.perform(multipart("/user/profile-picture")
                        .file(new MockMultipartFile("picture", "dashboard-avatar.png", "image/png", createPng()))
                        .param("returnToUserDashboard", "true")
                        .with(user("user@example.com").roles("USER"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/dashboard?editProfile=true"));

        mockMvc.perform(get("/account/profile-picture/{id}", userAccount.getId())
                        .with(user("admin@example.com").roles("SUPERADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"));

        mockMvc.perform(get("/account/profile-picture/{id}", adminAccount.getId())
                        .with(user("user@example.com").roles("USER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(multipart("/account/profile-picture")
                        .file(new MockMultipartFile("picture", "admin-avatar.png", "image/png", createPng()))
                        .param("returnToAdminDashboard", "true")
                        .with(user("admin@example.com").roles("SUPERADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard?editProfile=true"));
        assertThat(profilePictureRepository.findById(adminAccount.getId())).isPresent();
    }

    @Test
    void rejectsMalformedProfilePictureUploads() throws Exception {
        MockMultipartFile picture = new MockMultipartFile(
                "picture",
                "avatar.png",
                "image/png",
                "not an image".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/account/profile-picture")
                        .file(picture)
                        .with(user("user@example.com").roles("USER"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("errorMessage",
                        "Choose a valid PNG or JPEG profile picture."));

        assertThat(profilePictureRepository.findAll()).isEmpty();
    }

    @Test
    void staffAccountsCanEditTheirNamesFromAccountSettings() throws Exception {
        mockMvc.perform(get("/account/profile").with(user("admin@example.com").roles("SUPERADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("account-profile"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Your name")));

        mockMvc.perform(post("/account/profile")
                        .with(user("admin@example.com").roles("SUPERADMIN"))
                        .with(csrf())
                        .param("name", "Updated Administrator")
                        .param("currentPassword", "a-strong-admin-password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/account/profile"));

        Account updated = accountRepository.findByEmail("admin@example.com").orElseThrow();
        assertThat(updated.getName()).isEqualTo("Updated Administrator");
    }

    private byte[] createPng() throws IOException {
        BufferedImage image = new BufferedImage(4, 3, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, 0xff345c49);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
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
