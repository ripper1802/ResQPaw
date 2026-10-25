package com.resqpaw.web;

import com.resqpaw.account.Account;
import com.resqpaw.account.AccountRepository;
import com.resqpaw.account.AccountRole;
import com.resqpaw.operations.IncidentReport;
import com.resqpaw.operations.IncidentReportRepository;
import com.resqpaw.operations.IncidentStatus;
import com.resqpaw.operations.AnimalCompatibility;
import com.resqpaw.operations.PartnerProgramRepository;
import com.resqpaw.operations.RoleAuditLogRepository;
import com.resqpaw.operations.ShelterAnimal;
import com.resqpaw.operations.ShelterAnimalRepository;
import com.resqpaw.operations.AdoptionApplicationRepository;
import com.resqpaw.operations.AdoptionApplication;
import com.resqpaw.operations.ShelterStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest(properties = "spring.datasource.url=jdbc:sqlite:./data/resqpaw-test.db")
@AutoConfigureMockMvc
class RoleDashboardIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private IncidentReportRepository incidentRepository;

    @Autowired
    private AdoptionApplicationRepository adoptionRepository;

    @Autowired
    private ShelterAnimalRepository animalRepository;

    @Autowired
    private PartnerProgramRepository programRepository;

    @Autowired
    private RoleAuditLogRepository auditLogRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void resetData() {
        auditLogRepository.deleteAll();
        programRepository.deleteAll();
        adoptionRepository.deleteAll();
        animalRepository.deleteAll();
        incidentRepository.deleteAll();
        accountRepository.deleteAll();
        accountRepository.save(new Account("Citizen", "citizen@example.com",
                passwordEncoder.encode("a-strong-user-password"), AccountRole.USER));
        accountRepository.save(new Account("Responder", "responder@example.com",
                passwordEncoder.encode("a-strong-user-password"), AccountRole.RESPONDER));
        accountRepository.save(new Account("Shelter", "shelter@example.com",
                passwordEncoder.encode("a-strong-user-password"), AccountRole.SHELTER_ADMIN));
        accountRepository.save(new Account("Partner", "partner@example.com",
                passwordEncoder.encode("a-strong-user-password"), AccountRole.PARTNER_ORG));
        accountRepository.save(new Account("Admin", "admin@example.com",
                passwordEncoder.encode("a-strong-admin-password"), AccountRole.SUPERADMIN));
    }

    @Test
    void eachRoleCanRenderItsOwnDashboard() throws Exception {
        mockMvc.perform(get("/user/dashboard").with(user("citizen@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("user-dashboard"));
        mockMvc.perform(get("/responder/dashboard").with(user("responder@example.com").roles("RESPONDER")))
                .andExpect(status().isOk())
                .andExpect(view().name("responder-dashboard"));
        mockMvc.perform(get("/shelter/dashboard").with(user("shelter@example.com").roles("SHELTER_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("shelter-dashboard"));
        mockMvc.perform(get("/partner/dashboard").with(user("partner@example.com").roles("PARTNER_ORG")))
                .andExpect(status().isOk())
                .andExpect(view().name("partner-dashboard"));
        mockMvc.perform(get("/admin/dashboard").with(user("admin@example.com").roles("SUPERADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-dashboard"));
    }

    @Test
    void loginDashboardRouteDispatchesByAssignedRole() throws Exception {
        mockMvc.perform(get("/dashboard").with(user("citizen@example.com").roles("USER")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/dashboard"));
        mockMvc.perform(get("/dashboard").with(user("responder@example.com").roles("RESPONDER")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/responder/dashboard"));
        mockMvc.perform(get("/dashboard").with(user("shelter@example.com").roles("SHELTER_ADMIN")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/shelter/dashboard"));
        mockMvc.perform(get("/dashboard").with(user("partner@example.com").roles("PARTNER_ORG")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/partner/dashboard"));
        mockMvc.perform(get("/dashboard").with(user("admin@example.com").roles("SUPERADMIN")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));
    }

    @Test
    void publicRegistrationCannotAssignAnElevatedRole() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("name", "New Citizen")
                        .param("email", "new@example.com")
                        .param("password", "my-safe-password")
                        .param("role", "SUPERADMIN"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/dashboard"));

        assertThat(accountRepository.findByEmail("new@example.com").orElseThrow().getRole())
                .isEqualTo(AccountRole.USER);
    }

    @Test
    void citizenCanSubmitGpsReportWithPhoto() throws Exception {
        MockMultipartFile photo = new MockMultipartFile(
                "photo", "stray.png", "image/png", new byte[]{1, 2, 3});
        mockMvc.perform(multipart("/user/reports")
                        .file(photo)
                        .param("description", "Injured dog near the park")
                        .param("latitude", "14.5995")
                        .param("longitude", "120.9842")
                        .with(user("citizen@example.com").roles("USER"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/dashboard"));

        IncidentReport report = incidentRepository.findAll().get(0);
        assertThat(report.getLatitude()).isEqualTo(14.5995);
        assertThat(report.getLongitude()).isEqualTo(120.9842);
        assertThat(report.getStatus()).isEqualTo(IncidentStatus.PENDING);
        assertThat(report.getPhotoData()).containsExactly(1, 2, 3);
        mockMvc.perform(get("/user/reports/{id}/photo", report.getId())
                        .with(user("citizen@example.com").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/user/dashboard").with(user("citizen@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("user-dashboard"));
        mockMvc.perform(get("/responder/dashboard").with(user("responder@example.com").roles("RESPONDER")))
                .andExpect(status().isOk())
                .andExpect(view().name("responder-dashboard"));
    }

    @Test
    void responderMustAdvanceDispatchStatusOneStepAtATime() throws Exception {
        IncidentReport report = incidentRepository.save(new IncidentReport(
                "citizen@example.com", "Citizen", "Stray cat", 14.5, 120.9, null, null));
        mockMvc.perform(post("/responder/reports/{id}/status", report.getId())
                        .with(user("responder@example.com").roles("RESPONDER"))
                        .with(csrf())
                        .param("status", "EN_ROUTE"))
                .andExpect(status().is3xxRedirection());
        assertThat(incidentRepository.findById(report.getId()).orElseThrow().getStatus())
                .isEqualTo(IncidentStatus.PENDING);

        mockMvc.perform(post("/responder/reports/{id}/status", report.getId())
                        .with(user("responder@example.com").roles("RESPONDER"))
                        .with(csrf())
                        .param("status", "DISPATCHED"))
                .andExpect(status().is3xxRedirection());
        assertThat(incidentRepository.findById(report.getId()).orElseThrow().getStatus())
                .isEqualTo(IncidentStatus.DISPATCHED);
    }

    @Test
    void shelterIntakeTracksCapacityAndCompatibility() throws Exception {
        mockMvc.perform(post("/shelter/intake")
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN"))
                        .with(csrf())
                        .param("name", "Miso")
                        .param("species", "Cat")
                        .param("source", "Field unit")
                        .param("intakeDate", LocalDate.now().toString())
                        .param("vaccinationHistory", "Initial exam completed")
                        .param("compatibilityTags", "GOOD_WITH_CHILDREN")
                        .param("available", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/shelter/dashboard"));

        assertThat(animalRepository.count()).isEqualTo(1);
        assertThat(animalRepository.countByStatus(com.resqpaw.operations.ShelterStatus.IN_CARE)).isEqualTo(1);
        mockMvc.perform(get("/shelter/dashboard").with(user("shelter@example.com").roles("SHELTER_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(org.hamcrest.Matchers.containsString("Good with children")));
    }

    @Test
    void citizenCanFilterAnimalsByCompatibilityAndSubmitAnInquiry() throws Exception {
        ShelterAnimal animal = animalRepository.save(new ShelterAnimal(
                "Miso", "Cat", "Field unit", LocalDate.now().minusDays(2), null,
                "Vaccinations recorded", List.of(AnimalCompatibility.GOOD_WITH_CHILDREN), true));
        mockMvc.perform(get("/user/dashboard")
                        .with(user("citizen@example.com").roles("USER"))
                        .param("compatibility", "GOOD_WITH_CHILDREN", "GOOD_WITH_DOGS"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(org.hamcrest.Matchers.containsString("Miso")));

        mockMvc.perform(post("/user/adoptions")
                        .with(user("citizen@example.com").roles("USER"))
                        .with(csrf())
                        .param("animalId", animal.getId().toString())
                        .param("type", "FOSTER")
                        .param("compatibilityNotes", "Quiet home with prior cat experience"))
                .andExpect(status().is3xxRedirection());
        assertThat(adoptionRepository.findAll()).hasSize(1);
        mockMvc.perform(get("/shelter/dashboard").with(user("shelter@example.com").roles("SHELTER_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("shelter-dashboard"));
        AdoptionApplication application = adoptionRepository.findAll().get(0);
        mockMvc.perform(post("/shelter/applications/{id}/status", application.getId())
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN"))
                        .with(csrf())
                        .param("status", "APPROVED"))
                .andExpect(status().is3xxRedirection());
        assertThat(animalRepository.findById(animal.getId()).orElseThrow().getStatus())
                .isEqualTo(ShelterStatus.FOSTERED);
        assertThat(animalRepository.countByStatus(ShelterStatus.IN_CARE)).isZero();
    }

    @Test
    void citizenCanSeeListedAnimalWithoutCompatibilityProfileWhenFiltering() throws Exception {
        mockMvc.perform(post("/shelter/intake")
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN"))
                        .with(csrf())
                        .param("name", "Buddy")
                        .param("species", "Dog")
                        .param("source", "Field unit")
                        .param("intakeDate", LocalDate.now().toString())
                        .param("vaccinationHistory", "Initial exam completed")
                        .param("available", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/shelter/dashboard"));

        mockMvc.perform(get("/user/dashboard")
                        .with(user("citizen@example.com").roles("USER"))
                        .param("compatibility", "GOOD_WITH_DOGS"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(org.hamcrest.Matchers.containsString("Buddy")));
    }

    @Test
    void systemAdministratorCanAssignRolesAndTheChangeIsAudited() throws Exception {
        mockMvc.perform(post("/admin/accounts/role")
                        .with(user("admin@example.com").roles("SUPERADMIN"))
                        .with(csrf())
                        .param("email", "citizen@example.com")
                        .param("role", "RESPONDER"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));

        assertThat(accountRepository.findByEmail("citizen@example.com").orElseThrow().getRole())
                .isEqualTo(AccountRole.RESPONDER);
        assertThat(auditLogRepository.findTop20ByOrderByCreatedAtDesc()).hasSize(1);
        mockMvc.perform(get("/admin/dashboard").with(user("admin@example.com").roles("SUPERADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-dashboard"));
    }

    @Test
    void systemAdministratorCanCreateStaffAccountsButNotCitizens() throws Exception {
        mockMvc.perform(post("/admin/accounts")
                        .with(user("admin@example.com").roles("SUPERADMIN"))
                        .with(csrf())
                        .param("name", "New Field Responder")
                        .param("email", "new-responder@example.com")
                        .param("password", "a-strong-responder-password")
                        .param("role", "RESPONDER"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));

        Account created = accountRepository.findByEmail("new-responder@example.com").orElseThrow();
        assertThat(created.getRole()).isEqualTo(AccountRole.RESPONDER);
        assertThat(passwordEncoder.matches("a-strong-responder-password", created.getPasswordHash())).isTrue();
        assertThat(auditLogRepository.findTop20ByOrderByCreatedAtDesc())
                .anySatisfy(change -> {
                    assertThat(change.getActorEmail()).isEqualTo("admin@example.com");
                    assertThat(change.getTargetEmail()).isEqualTo("new-responder@example.com");
                    assertThat(change.getNewRole()).isEqualTo("RESPONDER");
                });

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "new-responder@example.com")
                        .param("password", "a-strong-responder-password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/responder/dashboard"));

        mockMvc.perform(post("/admin/accounts")
                        .with(user("admin@example.com").roles("SUPERADMIN"))
                        .with(csrf())
                        .param("name", "Citizen")
                        .param("email", "staff-created-citizen@example.com")
                        .param("password", "a-strong-citizen-password")
                        .param("role", "USER"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-dashboard"));
        assertThat(accountRepository.findByEmail("staff-created-citizen@example.com")).isEmpty();
    }

    @Test
    void onlySystemAdministratorsCanCreateStaffAccounts() throws Exception {
        mockMvc.perform(post("/admin/accounts")
                        .with(user("citizen@example.com").roles("USER"))
                        .with(csrf())
                        .param("name", "Unauthorized")
                        .param("email", "unauthorized@example.com")
                        .param("password", "a-strong-password")
                        .param("role", "RESPONDER"))
                .andExpect(status().isForbidden());
        assertThat(accountRepository.findByEmail("unauthorized@example.com")).isEmpty();
    }

    @Test
    void partnerCanCreateAndTrackSharedPrograms() throws Exception {
        mockMvc.perform(post("/partner/programs")
                        .with(user("partner@example.com").roles("PARTNER_ORG"))
                        .with(csrf())
                        .param("type", "SPAY_NEUTER")
                        .param("title", "North district clinic")
                        .param("details", "Coordinate veterinary staff and transport"))
                .andExpect(status().is3xxRedirection());
        assertThat(programRepository.count()).isEqualTo(1);
        mockMvc.perform(get("/partner/dashboard").with(user("partner@example.com").roles("PARTNER_ORG")))
                .andExpect(status().isOk())
                .andExpect(view().name("partner-dashboard"));
    }

    @Test
    void rolesCannotAccessOtherRoleDashboards() throws Exception {
        mockMvc.perform(get("/responder/dashboard").with(user("citizen@example.com").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/dashboard").with(user("partner@example.com").roles("PARTNER_ORG")))
                .andExpect(status().isForbidden());
    }
}
