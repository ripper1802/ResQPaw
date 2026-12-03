package com.resqpaw.web;

import com.resqpaw.account.Account;
import com.resqpaw.account.AccountProfileForm;
import com.resqpaw.account.AccountProfilePictureRepository;
import com.resqpaw.account.AccountRepository;
import com.resqpaw.account.AccountRole;
import com.resqpaw.operations.IncidentReport;
import com.resqpaw.operations.IncidentReportRepository;
import com.resqpaw.operations.IncidentDeployment;
import com.resqpaw.operations.IncidentDeploymentRepository;
import com.resqpaw.operations.IncidentDeploymentStatus;
import com.resqpaw.operations.IncidentStatus;
import com.resqpaw.operations.IncidentStatusEventRepository;
import com.resqpaw.operations.IncidentType;
import com.resqpaw.operations.IncidentUrgency;
import com.resqpaw.operations.LostFoundPetRepository;
import com.resqpaw.operations.ForumPostRepository;
import com.resqpaw.operations.AnimalCompatibility;
import com.resqpaw.operations.PartnerProgramRepository;
import com.resqpaw.operations.FosterAssignmentRepository;
import com.resqpaw.operations.FosterCaregiverRepository;
import com.resqpaw.operations.PartnerVolunteerRepository;
import com.resqpaw.operations.SharedAidListingRepository;
import com.resqpaw.operations.ResponderQueueEntry;
import com.resqpaw.operations.ResponderQueueRepository;
import com.resqpaw.operations.OperationsService;
import com.resqpaw.operations.RoleAuditLogRepository;
import com.resqpaw.operations.ShelterAnimal;
import com.resqpaw.operations.ShelterAnimalRepository;
import com.resqpaw.operations.ShelterCareLogRepository;
import com.resqpaw.operations.AdoptionApplicationRepository;
import com.resqpaw.operations.AdoptionApplication;
import com.resqpaw.operations.ShelterStatus;
import com.resqpaw.operations.AdoptionStatus;
import com.resqpaw.operations.AdoptionType;
import com.resqpaw.operations.ShelterCareType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
    private AccountProfilePictureRepository profilePictureRepository;

    @Autowired
    private IncidentReportRepository incidentRepository;

    @Autowired
    private IncidentStatusEventRepository incidentStatusEventRepository;

    @Autowired
    private IncidentDeploymentRepository incidentDeploymentRepository;

    @Autowired
    private ResponderQueueRepository responderQueueRepository;

    @Autowired
    private OperationsService operationsService;

    @Autowired
    private LostFoundPetRepository lostFoundPetRepository;

    @Autowired
    private ForumPostRepository forumPostRepository;

    @Autowired
    private AdoptionApplicationRepository adoptionRepository;

    @Autowired
    private ShelterAnimalRepository animalRepository;

    @Autowired
    private ShelterCareLogRepository shelterCareLogRepository;

    @Autowired
    private PartnerProgramRepository programRepository;

    @Autowired
    private FosterCaregiverRepository fosterCaregiverRepository;

    @Autowired
    private FosterAssignmentRepository fosterAssignmentRepository;

    @Autowired
    private PartnerVolunteerRepository partnerVolunteerRepository;

    @Autowired
    private SharedAidListingRepository sharedAidListingRepository;

    @Autowired
    private RoleAuditLogRepository auditLogRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void resetData() {
        auditLogRepository.deleteAll();
        incidentDeploymentRepository.deleteAll();
        responderQueueRepository.deleteAll();
        fosterAssignmentRepository.deleteAll();
        fosterCaregiverRepository.deleteAll();
        partnerVolunteerRepository.deleteAll();
        sharedAidListingRepository.deleteAll();
        programRepository.deleteAll();
        adoptionRepository.deleteAll();
        shelterCareLogRepository.deleteAll();
        forumPostRepository.deleteAll();
        lostFoundPetRepository.deleteAll();
        animalRepository.deleteAll();
        incidentRepository.deleteAll();
        profilePictureRepository.deleteAll();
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
    void homePageDisplaysFullScreenWelcomeSplash() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(content().string(containsString("class=\"system-welcome-splash\"")))
                .andExpect(content().string(containsString("class=\"system-welcome-logo\"")))
                .andExpect(content().string(containsString("WELCOME TO")));
    }

    @Test
    void eachRoleCanRenderItsOwnDashboard() throws Exception {
        mockMvc.perform(get("/user/dashboard").with(user("citizen@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("user-dashboard"))
                .andExpect(content().string(containsString("account-avatar")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        containsString("account-profile-controls"))))
                .andExpect(content().string(containsString(
                        "class=\"dashboard-home-link button button-small button-outline\" href=\"/\">Home</a>")))
                .andExpect(content().string(containsString("class=\"partner-sidebar citizen-sidebar\"")))
                .andExpect(content().string(containsString("Community workspace")))
                .andExpect(content().string(containsString("Overview")))
                .andExpect(content().string(containsString("Incident reports")))
                .andExpect(content().string(containsString("Lost &amp; found")))
                .andExpect(content().string(containsString(
                        "href=\"/user/dashboard?editProfile=true\"")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        containsString("<strong>Your profile</strong>"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        containsString("id=\"incident-report-form\""))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        containsString("Make a difference for a paw in need."))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        containsString("citizen-action-card"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        containsString("How can we help today?"))))
                .andExpect(content().string(containsString("Animal safety reminder")));
        mockMvc.perform(get("/user/dashboard")
                        .param("editProfile", "true")
                        .with(user("citizen@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("user-dashboard"))
                .andExpect(content().string(containsString("partner-profile-editor")))
                .andExpect(content().string(containsString("citizen-profile-picture-dialog")))
                .andExpect(content().string(containsString("name=\"returnToUserDashboard\" value=\"true\"")))
                .andExpect(content().string(containsString("View profile photo")))
                .andExpect(content().string(containsString("Back to edit profile")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        containsString("citizen-sidebar-profile"))));
        mockMvc.perform(get("/user/incidents").with(user("citizen@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Your current location has not been shared.")))
                .andExpect(content().string(containsString("Show my current location")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        containsString("Available for adoption or fostering"))));
        mockMvc.perform(get("/user/adoption").with(user("citizen@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Available for adoption or fostering")));
        mockMvc.perform(get("/user/lost-found").with(user("citizen@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lost &amp; found pet registry")));
        mockMvc.perform(get("/user/profile").with(user("citizen@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Your profile")))
                .andExpect(content().string(containsString("profile-picture-preview")));
        mockMvc.perform(get("/responder/dashboard").with(user("responder@example.com").roles("RESPONDER")))
                .andExpect(status().isOk())
                .andExpect(view().name("responder-dashboard"))
                .andExpect(content().string(containsString("account-avatar")))
                .andExpect(content().string(containsString(
                        "class=\"dashboard-home-link button button-small button-outline\" href=\"/\">Home</a>")))
                .andExpect(content().string(containsString(
                        "href=\"/responder/dashboard?editProfile=true\"")))
                .andExpect(content().string(containsString("Deployment requests")))
                .andExpect(content().string(containsString("Your queue position")))
                .andExpect(content().string(containsString("citizen-dashboard-transitions.css")))
                .andExpect(content().string(containsString("data-responder-view-panel=\"overview\"")))
                .andExpect(content().string(containsString("data-responder-view=\"requests\"")));
        mockMvc.perform(get("/responder/dashboard")
                        .param("editProfile", "true")
                        .with(user("responder@example.com").roles("RESPONDER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("partner-profile-editor")))
                .andExpect(content().string(containsString("citizen-profile-form")))
                .andExpect(content().string(containsString("responder-profile-picture-dialog")))
                .andExpect(content().string(containsString("action=\"/responder/profile\"")))
                .andExpect(content().string(containsString("action=\"/account/profile-picture\"")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        containsString("citizen-sidebar-profile"))));
        mockMvc.perform(get("/shelter/dashboard").with(user("shelter@example.com").roles("SHELTER_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("shelter-dashboard"))
                .andExpect(content().string(containsString("account-avatar")))
                .andExpect(content().string(containsString(
                        "class=\"dashboard-home-link button button-small button-outline\" href=\"/\">Home</a>")))
                .andExpect(content().string(containsString(
                        "href=\"/shelter/dashboard?editProfile=true\"")))
                .andExpect(content().string(containsString("data-shelter-view-panel=\"overview\"")))
                .andExpect(content().string(containsString("data-shelter-view=\"inventory\"")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        containsString("Record shelter intake"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        containsString("action=\"/shelter/intake\""))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        containsString("data-shelter-view=\"intake\""))));
        mockMvc.perform(get("/shelter/dashboard")
                        .param("editProfile", "true")
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("shelter-dashboard"))
                .andExpect(content().string(containsString("partner-profile-editor")))
                .andExpect(content().string(containsString("citizen-profile-form")))
                .andExpect(content().string(containsString("shelter-profile-picture-dialog")))
                .andExpect(content().string(containsString("action=\"/shelter/profile\"")))
                .andExpect(content().string(containsString("action=\"/account/profile-picture\"")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        containsString("citizen-sidebar-profile"))));
        mockMvc.perform(get("/partner/dashboard").with(user("partner@example.com").roles("PARTNER_ORG")))
                .andExpect(status().isOk())
                .andExpect(view().name("partner-dashboard"))
                .andExpect(content().string(containsString("account-avatar")))
                .andExpect(content().string(containsString("Partner")))
                .andExpect(content().string(containsString("partner@example.com")))
                .andExpect(content().string(containsString(
                        "href=\"/partner/dashboard?editProfile=true\"")))
                .andExpect(content().string(containsString("Edit profile")))
                .andExpect(content().string(containsString(
                        "class=\"dashboard-home-link button button-small button-outline\" href=\"/\">Home</a>")));
        mockMvc.perform(get("/account/profile").with(user("partner@example.com").roles("PARTNER_ORG")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Update your")))
                .andExpect(content().string(containsString("Save name")));
    }

    @Test
    void shelterCanUpdateItsProfileFromTheDashboard() throws Exception {
        mockMvc.perform(post("/shelter/profile")
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN"))
                        .with(csrf())
                        .param("name", "Updated Shelter")
                        .param("email", "shelter@example.com")
                        .param("currentPassword", "a-strong-user-password")
                        .param("returnToShelterDashboard", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/shelter/dashboard?editProfile=true"))
                        .andExpect(result -> assertThat(result.getFlashMap().get("successMessage"))
                                .isEqualTo("Your profile was updated."));

        assertThat(accountRepository.findByEmail("shelter@example.com").orElseThrow().getName())
                .isEqualTo("Updated Shelter");
    }

    @Test
    void responderCanUpdateItsProfileFromTheDashboard() throws Exception {
        mockMvc.perform(post("/responder/profile")
                        .with(user("responder@example.com").roles("RESPONDER"))
                        .with(csrf())
                        .param("name", "Updated Responder")
                        .param("email", "responder@example.com")
                        .param("currentPassword", "a-strong-user-password")
                        .param("returnToResponderDashboard", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/responder/dashboard?editProfile=true"))
                .andExpect(result -> assertThat(result.getFlashMap().get("successMessage"))
                        .isEqualTo("Your profile was updated."));

        assertThat(accountRepository.findByEmail("responder@example.com").orElseThrow().getName())
                .isEqualTo("Updated Responder");
    }

    @Test
    void invalidShelterProfileUpdateKeepsEditorOpenWithoutFlashingPasswords() throws Exception {
        MvcResult updateResult = mockMvc.perform(post("/shelter/profile")
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN"))
                        .with(csrf())
                        .param("name", "Shelter")
                        .param("email", "shelter@example.com")
                        .param("currentPassword", "incorrect-password")
                        .param("newPassword", "new-strong-password")
                        .param("returnToShelterDashboard", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/shelter/dashboard?editProfile=true"))
                .andReturn();

        AccountProfileForm profileForm = (AccountProfileForm) updateResult.getFlashMap().get("profileForm");
        assertThat(profileForm.getCurrentPassword()).isEmpty();
        assertThat(profileForm.getNewPassword()).isEmpty();
        assertThat(updateResult.getFlashMap().get(
                "org.springframework.validation.BindingResult.profileForm")).isNotNull();

        mockMvc.perform(get("/shelter/dashboard")
                        .param("editProfile", "true")
                        .flashAttrs(updateResult.getFlashMap())
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("shelter-dashboard"))
                .andExpect(content().string(containsString("Your current password is incorrect.")));
    }

    @Test
    void citizenOverviewShowsOnlyTheirIncidentReportCounts() throws Exception {
        incidentRepository.save(new IncidentReport(
                "citizen@example.com", "Citizen", "Active report", 14.5, 120.9, null, null));
        IncidentReport resolved = new IncidentReport(
                "citizen@example.com", "Citizen", "Resolved report", 14.6, 121.0, null, null);
        resolved.updateStatus(IncidentStatus.RESOLVED);
        incidentRepository.save(resolved);
        incidentRepository.save(new IncidentReport(
                "another@example.com", "Another resident", "Other report", 14.7, 121.1, null, null));

        String dashboard = mockMvc.perform(get("/user/dashboard")
                        .with(user("citizen@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(dashboard)
                .contains("Incident reports submitted", "Reports in progress", "Resolved reports");
        assertThat(dashboard.matches(
                "(?s).*<span>Incident reports submitted</span>\\s*<strong>2</strong>.*")).isTrue();
        assertThat(dashboard.matches(
                "(?s).*<span>Reports in progress</span>\\s*<strong>1</strong>.*")).isTrue();
        assertThat(dashboard.matches(
                "(?s).*<span>Resolved reports</span>\\s*<strong>1</strong>.*")).isTrue();
    }

    @Test
    void welfareProfileCanBeEditedWithoutLeavingTheDashboard() throws Exception {
        mockMvc.perform(get("/partner/dashboard")
                        .param("editProfile", "true")
                        .with(user("partner@example.com").roles("PARTNER_ORG")))
                .andExpect(status().isOk())
                .andExpect(view().name("partner-dashboard"))
                .andExpect(content().string(containsString("partner-profile-editor")))
                .andExpect(content().string(containsString("name=\"returnToPartnerDashboard\" value=\"true\"")))
                .andExpect(content().string(containsString("View profile photo")))
                .andExpect(content().string(containsString("Back to edit profile")))
                .andExpect(content().string(containsString("partner-profile-picture-expanded")))
                .andExpect(content().string(containsString("partner-profile-picture-dialog")))
                .andExpect(content().string(containsString("showModal()")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        containsString("target=\"_blank\""))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        containsString("partner-sidebar-profile"))));

        var invalidProfileUpdate = mockMvc.perform(post("/account/profile")
                        .with(user("partner@example.com").roles("PARTNER_ORG"))
                        .with(csrf())
                        .param("name", "Updated Partner Name")
                        .param("currentPassword", "incorrect-password")
                        .param("returnToPartnerDashboard", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/partner/dashboard?editProfile=true"))
                .andReturn();
        assertThat(invalidProfileUpdate.getFlashMap().get("errorMessage"))
                .isEqualTo("Your current password is incorrect.");
        assertThat(invalidProfileUpdate.getFlashMap().get("profileEditName"))
                .isEqualTo("Updated Partner Name");

        mockMvc.perform(post("/account/profile")
                        .with(user("partner@example.com").roles("PARTNER_ORG"))
                        .with(csrf())
                        .param("name", "Updated Partner Name")
                        .param("currentPassword", "a-strong-user-password")
                        .param("returnToPartnerDashboard", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/partner/dashboard?editProfile=true"));
        assertThat(accountRepository.findByEmail("partner@example.com").orElseThrow().getName())
                .isEqualTo("Updated Partner Name");
        mockMvc.perform(get("/admin/dashboard").with(user("admin@example.com").roles("SUPERADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-dashboard"))
                .andExpect(content().string(containsString("account-avatar")))
                .andExpect(content().string(containsString("citizen-dashboard-page admin-dashboard-page")))
                .andExpect(content().string(containsString("admin-workspace-nav")))
                .andExpect(content().string(containsString("data-admin-view-panel=\"overview\"")))
                .andExpect(content().string(containsString("Accounts and role assignments")))
                .andExpect(content().string(containsString(
                        "class=\"dashboard-home-link button button-small button-outline\" href=\"/\">Home</a>")))
                .andExpect(content().string(containsString(
                        "Permanently delete the account ${email}? This action cannot be undone.")));
    }

    @Test
    void welfareDashboardNavigationSeparatesOperationsIntoPages() throws Exception {
        String[][] pages = {
                {"/partner/dashboard", "dashboard", "Regional network overview"},
                {"/partner/responders", "responders", "Field deployment queue"},
                {"/partner/programs", "programs", "Propose a coordination program"},
                {"/partner/foster-care", "foster-care", "Foster homes and placements"},
                {"/partner/volunteers", "volunteers", "Onboard volunteers"},
                {"/partner/aid", "aid", "Inter-agency aid board"},
                {"/partner/incidents", "incidents", "Shared incident reports"},
                {"/partner/shelter", "shelter", "Facility inventory"},
                {"/partner/deployments", "deployments", "Deployment history"}
        };
        incidentRepository.save(new IncidentReport(
                "citizen@example.com", "Citizen", "Stray dog near park", 14.5, 120.9, null, null));

        for (String[] page : pages) {
            var response = mockMvc.perform(get(page[0]).with(user("partner@example.com").roles("PARTNER_ORG")))
                    .andExpect(status().isOk())
                    .andExpect(view().name("partner-dashboard"))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.model()
                            .attribute("currentPage", page[1]))
                    .andExpect(content().string(containsString(page[2])))
                    .andExpect(content().string(containsString("aria-current=\"page\"")))
                    .andReturn();
            if (page[1].equals("incidents")) {
                assertThat(response.getResponse().getContentAsString())
                        .contains("class=\"account-table partner-incident-table\"",
                                "data-label=\"Status / dispatch\"",
                                "name=\"shelterId\"",
                                "Shelter - 0/100 occupied, 100 available");
            }
            if (page[1].equals("shelter")) {
                assertThat(response.getResponse().getContentAsString())
                        .contains("<th>Occupancy</th>", "<th>Capacity</th>", "<th>Availability</th>");
            }
        }
    }

    @Test
    void homeRouteShowsPublicPageToGuestsAndSignedInUsers() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(content().string(containsString("Sign in")));

        MockHttpSession session = (MockHttpSession) mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "citizen@example.com")
                        .param("password", "a-strong-user-password"))
                .andExpect(status().is3xxRedirection())
                .andReturn()
                .getRequest()
                .getSession(false);
        assertThat(session).isNotNull();

        mockMvc.perform(get("/").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(content().string(containsString("account-avatar")))
                .andExpect(content().string(containsString("/account/profile-picture/")))
                .andExpect(content().string(containsString(
                        "class=\"button button-small button-dark\" href=\"/dashboard\">Back to my dashboard</a>")));
        mockMvc.perform(get("/dashboard").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/dashboard"));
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
                        .param("preferredSpecies", "DOG")
                        .param("preferredAgeGroup", "ADULT")
                        .param("preferredSize", "MEDIUM")
                        .param("preferredBreed", "Labrador")
                        .param("preferredTemperament", "ACTIVE_HOME")
                        .param("role", "SUPERADMIN"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/dashboard"));

        Account account = accountRepository.findByEmail("new@example.com").orElseThrow();
        assertThat(account.getRole()).isEqualTo(AccountRole.USER);
        assertThat(account.getPreferredSpecies()).isEqualTo("DOG");
        assertThat(account.getPreferredAgeGroup()).isEqualTo("ADULT");
        assertThat(account.getPreferredBreed()).isEqualTo("Labrador");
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
                .andExpect(redirectedUrl("/user/incidents"));

        IncidentReport report = incidentRepository.findAll().get(0);
        assertThat(report.getLatitude()).isEqualTo(14.5995);
        assertThat(report.getLongitude()).isEqualTo(120.9842);
        assertThat(report.getStatus()).isEqualTo(IncidentStatus.PENDING);
        assertThat(report.getPhotoData()).containsExactly(1, 2, 3);
        mockMvc.perform(get("/user/reports/{id}/photo", report.getId())
                        .with(user("citizen@example.com").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/user/incidents").with(user("citizen@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("user-dashboard"))
                .andExpect(content().string(containsString("Looking up place name…")))
                .andExpect(content().string(containsString("data-latitude=\"14.5995\"")))
                .andExpect(content().string(containsString("resolveIncidentLocations();")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString(">14.5995, 120.9842</a>"))));
        mockMvc.perform(get("/responder/dashboard").with(user("responder@example.com").roles("RESPONDER")))
                .andExpect(status().isOk())
                .andExpect(view().name("responder-dashboard"));
    }

    @Test
    void citizenCanSubmitUrgentVideoReportAndSeeStatusHistory() throws Exception {
        MockMultipartFile video = new MockMultipartFile(
                "photo", "bite.mp4", "video/mp4", new byte[]{1, 2, 3});
        mockMvc.perform(multipart("/user/reports")
                        .file(video)
                        .param("description", "A resident was bitten by a stray dog")
                        .param("latitude", "14.5995")
                        .param("longitude", "120.9842")
                        .param("incidentType", "BITE_INCIDENT")
                        .param("urgency", "CRITICAL")
                        .param("reportedSpecies", "Dog")
                        .with(user("citizen@example.com").roles("USER"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());

        var report = incidentRepository.findAll().get(0);
        assertThat(report.getIncidentType()).isEqualTo(IncidentType.BITE_INCIDENT);
        assertThat(report.getUrgency()).isEqualTo(IncidentUrgency.CRITICAL);
        assertThat(report.getReportedSpecies()).isEqualTo("Dog");
        assertThat(report.getPhotoContentType()).isEqualTo("video/mp4");
        mockMvc.perform(post("/partner/incidents/{id}/deploy", report.getId())
                        .with(user("partner@example.com").roles("PARTNER_ORG"))
                        .with(csrf())
                        .param("shelterId", accountRepository.findByEmail("shelter@example.com")
                                .orElseThrow().getId().toString()))
                .andExpect(status().is3xxRedirection());
        IncidentDeployment deployment = incidentDeploymentRepository.findByIncident_IdOrderByCreatedAtDesc(
                report.getId()).get(0);
        assertThat(deployment.getShelterDestination()).isEqualTo("Shelter");
        assertThat(deployment.getShelterAccountId())
                .isEqualTo(accountRepository.findByEmail("shelter@example.com").orElseThrow().getId());
        mockMvc.perform(post("/responder/deployments/{id}/accept", deployment.getId())
                        .with(user("responder@example.com").roles("RESPONDER"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/responder/reports/{id}/status", report.getId())
                        .with(user("responder@example.com").roles("RESPONDER"))
                        .with(csrf())
                        .param("status", "EN_ROUTE")
                        .param("missionReport", "Arrived and began assessing the animal."))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/responder/dashboard")
                        .with(user("responder@example.com").roles("RESPONDER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Citizen report reference")))
                .andExpect(content().string(containsString("Reported urgency:")))
                .andExpect(content().string(containsString("Reported species:")))
                .andExpect(content().string(containsString("value=\"Dog\"")));
        assertThat(incidentStatusEventRepository.findByIncident_IdOrderByChangedAtAsc(report.getId()))
                .extracting(event -> event.getStatus())
                .containsExactly(IncidentStatus.PENDING, IncidentStatus.DISPATCHED, IncidentStatus.EN_ROUTE);
    }

    @Test
    void neglectedReportsReceiveSequentialReferenceNumbers() throws Exception {
        MvcResult firstSubmission = mockMvc.perform(post("/user/reports")
                        .with(user("citizen@example.com").roles("USER"))
                        .with(csrf())
                        .param("description", "An animal needs care")
                        .param("latitude", "14.5995")
                        .param("longitude", "120.9842")
                        .param("incidentType", "NEGLECTED")
                        .param("urgency", "MEDIUM"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        MvcResult secondSubmission = mockMvc.perform(post("/user/reports")
                        .with(user("citizen@example.com").roles("USER"))
                        .with(csrf())
                        .param("description", "Another animal needs care")
                        .param("latitude", "14.6000")
                        .param("longitude", "120.9850")
                        .param("incidentType", "STRAY_SIGHTING")
                        .param("urgency", "MEDIUM"))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        List<IncidentReport> reports = incidentRepository.findAll().stream()
                .sorted(Comparator.comparing(IncidentReport::getId))
                .toList();
        assertThat(reports).hasSize(2);
        assertThat(reports.get(0).getIncidentType()).isEqualTo(IncidentType.NEGLECTED);
        assertThat(reports.get(0).getReferenceNumber()).matches("\\d{6,}");
        assertThat(reports.get(1).getId()).isEqualTo(reports.get(0).getId() + 1);
        assertThat(firstSubmission.getFlashMap().get("successMessage"))
                .isEqualTo("Your incident report was submitted. Reference number: "
                        + reports.get(0).getReferenceNumber() + ".");
        assertThat(secondSubmission.getFlashMap().get("successMessage"))
                .isEqualTo("Your incident report was submitted. Reference number: "
                        + reports.get(1).getReferenceNumber() + ".");

        mockMvc.perform(get("/user/incidents").with(user("citizen@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(reports.get(0).getReferenceNumber())))
                .andExpect(content().string(containsString(reports.get(1).getReferenceNumber())))
                .andExpect(content().string(containsString(
                        "<th scope=\"col\">No.</th><th scope=\"col\">Reference</th><th scope=\"col\">Reported</th>")))
                .andExpect(content().string(containsString("citizen-incident-table-wrap")))
                .andExpect(content().string(containsString("data-label=\"No.\"")))
                .andExpect(content().string(containsString("data-label=\"No.\">1</td>")))
                .andExpect(content().string(containsString("data-label=\"No.\">2</td>")));
    }

    @Test
    void citizenCanCreateAndResolveLostPetListing() throws Exception {
        mockMvc.perform(post("/user/lost-found")
                        .with(user("citizen@example.com").roles("USER"))
                        .with(csrf())
                        .param("status", "LOST")
                        .param("publicContactEmail", "citizen@example.com")
                        .param("name", "Mochi")
                        .param("species", "Cat")
                        .param("breed", "Tabby")
                        .param("description", "Gray collar, white paws")
                        .param("lastSeenLocation", "Central Park")
                        .param("lastSeenDate", LocalDate.now().toString())
                        .param("latitude", "14.5")
                        .param("longitude", "120.9"))
                .andExpect(status().is3xxRedirection());
        var listing = lostFoundPetRepository.findAll().get(0);
        mockMvc.perform(get("/user/lost-found").with(user("citizen@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mochi")))
                .andExpect(content().string(containsString("Central Park")));
        mockMvc.perform(post("/user/lost-found/{id}/reunited", listing.getId())
                        .with(user("citizen@example.com").roles("USER"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(lostFoundPetRepository.findById(listing.getId()).orElseThrow().getStatus().name())
                .isEqualTo("REUNITED");
    }

    @Test
    void citizenCanStartAndReplyToCommunityDiscussion() throws Exception {
        mockMvc.perform(post("/user/forum")
                        .with(user("citizen@example.com").roles("USER"))
                        .with(csrf())
                        .param("category", "PET_CARE")
                        .param("title", "Keeping a new rescue comfortable")
                        .param("body", "What helped your pet settle in?")
                )
                .andExpect(status().is3xxRedirection());
        var post = forumPostRepository.findTop20ByOrderByCreatedAtDesc().get(0);
        mockMvc.perform(post("/user/forum/{id}/replies", post.getId())
                        .with(user("citizen@example.com").roles("USER"))
                        .with(csrf())
                        .param("body", "A quiet room and a consistent routine helped."))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/user/adoption").with(user("citizen@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Keeping a new rescue comfortable")))
                .andExpect(content().string(containsString("A quiet room and a consistent routine helped.")));
    }

    @Test
    void citizenPreferencesRankAvailableAnimalsAndApplicationCanScheduleMeetAndGreet() throws Exception {
        ShelterAnimal match = new ShelterAnimal(
                "Preference Match", "Dog", "Rescue", LocalDate.now(), null, "",
                List.of(AnimalCompatibility.ACTIVE_HOME), true);
        match.updateAdoptionDetails("Labrador", "ADULT", "MEDIUM");
        match.assignToShelter(accountRepository.findByEmail("shelter@example.com").orElseThrow().getId());
        animalRepository.save(match);
        ShelterAnimal other = new ShelterAnimal(
                "Other Companion", "Cat", "Rescue", LocalDate.now(), null, "", List.of(), true);
        animalRepository.save(other);

        mockMvc.perform(post("/user/preferences")
                        .with(user("citizen@example.com").roles("USER"))
                        .with(csrf())
                        .param("species", "DOG")
                        .param("ageGroup", "ADULT")
                        .param("size", "MEDIUM")
                        .param("breed", "Labrador")
                        .param("temperament", "ACTIVE_HOME"))
                .andExpect(status().is3xxRedirection());
        String dashboard = mockMvc.perform(get("/user/adoption")
                        .with(user("citizen@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(dashboard.indexOf("Preference Match"))
                .isLessThan(dashboard.indexOf("Other Companion"));

        mockMvc.perform(post("/user/adoptions")
                        .with(user("citizen@example.com").roles("USER"))
                        .with(csrf())
                        .param("animalId", match.getId().toString())
                        .param("type", "ADOPTION")
                        .param("compatibilityNotes", "Our active family is ready.")
                        .param("householdDetails", "Two adults and one child.")
                        .param("petExperience", "We have cared for dogs for years.")
                        .param("meetGreetAt", LocalDate.now().plusDays(2).atTime(12, 0).toString())
                        .param("meetGreetFormat", "ONLINE"))
                .andExpect(status().is3xxRedirection());
        AdoptionApplication application = adoptionRepository.findAll().get(0);
        assertThat(application.getHouseholdDetails()).contains("Two adults");

        mockMvc.perform(post("/shelter/applications/{id}/status", application.getId())
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN"))
                        .with(csrf())
                        .param("stage", "IN_REVIEW"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/shelter/applications/{id}/status", application.getId())
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN"))
                        .with(csrf())
                        .param("stage", "MEET_AND_GREET_SCHEDULED")
                        .param("meetGreetAt", LocalDate.now().plusDays(3).atTime(10, 30).toString())
                        .param("meetGreetFormat", "IN_PERSON"))
                .andExpect(status().is3xxRedirection());
        assertThat(adoptionRepository.findById(application.getId()).orElseThrow().getStatus())
                .isEqualTo(AdoptionStatus.IN_REVIEW);
        assertThat(adoptionRepository.findById(application.getId()).orElseThrow().getStage().name())
                .isEqualTo("MEET_AND_GREET_SCHEDULED");
        mockMvc.perform(get("/user/adoption").with(user("citizen@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("MEET AND GREET SCHEDULED")));
        mockMvc.perform(get("/shelter/dashboard").with(user("shelter@example.com").roles("SHELTER_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Keep scheduled")));
    }

    @Test
    void responderMustAcceptDeploymentAndAdvanceMissionOneStepAtATime() throws Exception {
        IncidentReport report = incidentRepository.save(new IncidentReport(
                "citizen@example.com", "Citizen", "Stray cat", 14.5, 120.9, null, null));
        mockMvc.perform(post("/partner/incidents/{id}/deploy", report.getId())
                        .with(user("partner@example.com").roles("PARTNER_ORG"))
                        .with(csrf())
                        .param("shelterDestination", "Municipal Animal Shelter"))
                .andExpect(status().is3xxRedirection());
        IncidentDeployment deployment = incidentDeploymentRepository.findByIncident_IdOrderByCreatedAtDesc(
                report.getId()).get(0);
        mockMvc.perform(post("/responder/reports/{id}/status", report.getId())
                        .with(user("responder@example.com").roles("RESPONDER"))
                        .with(csrf())
                        .param("status", "ANIMAL_SECURED"))
                .andExpect(status().isForbidden());
        assertThat(incidentRepository.findById(report.getId()).orElseThrow().getStatus())
                .isEqualTo(IncidentStatus.PENDING);

        mockMvc.perform(post("/responder/deployments/{id}/accept", deployment.getId())
                        .with(user("responder@example.com").roles("RESPONDER"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(incidentRepository.findById(report.getId()).orElseThrow().getStatus())
                .isEqualTo(IncidentStatus.DISPATCHED);
        mockMvc.perform(post("/responder/reports/{id}/status", report.getId())
                        .with(user("responder@example.com").roles("RESPONDER"))
                        .with(csrf())
                        .param("status", "ANIMAL_SECURED"))
                .andExpect(status().is3xxRedirection());
        assertThat(incidentRepository.findById(report.getId()).orElseThrow().getStatus())
                .isEqualTo(IncidentStatus.DISPATCHED);
        mockMvc.perform(post("/responder/reports/{id}/status", report.getId())
                        .with(user("responder@example.com").roles("RESPONDER"))
                        .with(csrf())
                        .param("status", "EN_ROUTE")
                        .param("missionReport", "Departed for the reported location and contacted the reporter."))
                .andExpect(status().is3xxRedirection());
        assertThat(incidentRepository.findById(report.getId()).orElseThrow().getStatus())
                .isEqualTo(IncidentStatus.EN_ROUTE);
    }

    @Test
    void partnerDispatchUsesFifoAvailableRespondersAndTracksDeclinesAndHandover() throws Exception {
        accountRepository.save(new Account("Responder Two", "responder-two@example.com",
                passwordEncoder.encode("a-strong-user-password"), AccountRole.RESPONDER));
        IncidentReport firstReport = incidentRepository.save(new IncidentReport(
                "citizen@example.com", "Citizen", "Injured dog", 14.5, 120.9, null, null));
        IncidentReport secondReport = incidentRepository.save(new IncidentReport(
                "citizen@example.com", "Citizen", "Stray cat", 14.6, 121.0, null, null));
        mockMvc.perform(get("/partner/responders").with(user("partner@example.com").roles("PARTNER_ORG")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Field deployment queue")));
        assertThat(responderQueueRepository.findAllByOrderByQueuePositionAsc())
                .extracting(ResponderQueueEntry::getResponderEmail)
                .containsExactly("responder@example.com", "responder-two@example.com");

        mockMvc.perform(post("/partner/incidents/{id}/deploy", firstReport.getId())
                        .with(user("partner@example.com").roles("PARTNER_ORG")).with(csrf())
                        .param("shelterDestination", "Central Animal Shelter"))
                .andExpect(status().is3xxRedirection());
        IncidentDeployment firstDeployment = incidentDeploymentRepository
                .findByIncident_IdOrderByCreatedAtDesc(firstReport.getId()).get(0);
        assertThat(firstDeployment.getResponderEmail()).isEqualTo("responder@example.com");

        mockMvc.perform(post("/partner/incidents/{id}/deploy", firstReport.getId())
                        .with(user("partner@example.com").roles("PARTNER_ORG")).with(csrf())
                        .param("shelterDestination", "Central Animal Shelter"))
                .andExpect(status().is3xxRedirection());
        assertThat(incidentDeploymentRepository.findByIncident_IdOrderByCreatedAtDesc(firstReport.getId()))
                .hasSize(1);

        mockMvc.perform(post("/partner/incidents/{id}/deploy", secondReport.getId())
                        .with(user("partner@example.com").roles("PARTNER_ORG")).with(csrf())
                        .param("shelterDestination", "City Veterinary Clinic"))
                .andExpect(status().is3xxRedirection());
        IncidentDeployment secondDeployment = incidentDeploymentRepository
                .findByIncident_IdOrderByCreatedAtDesc(secondReport.getId()).get(0);
        assertThat(secondDeployment.getResponderEmail()).isEqualTo("responder-two@example.com");

        mockMvc.perform(post("/responder/deployments/{id}/accept", firstDeployment.getId())
                        .with(user("responder@example.com").roles("RESPONDER")).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/responder/deployments/{id}/accept", secondDeployment.getId())
                        .with(user("responder@example.com").roles("RESPONDER")).with(csrf()))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/responder/reports/{id}/status", firstReport.getId())
                        .with(user("responder@example.com").roles("RESPONDER")).with(csrf())
                        .param("status", "EN_ROUTE")
                        .param("missionReport", "Arrived, confirmed the animal's location, and prepared safe capture equipment."))
                .andExpect(status().is3xxRedirection());
        MockMultipartFile triagePhoto = new MockMultipartFile(
                "conditionPhoto", "condition.png", "image/png", new byte[]{4, 5, 6});
        MockMultipartFile additionalTriagePhoto = new MockMultipartFile(
                "conditionPhoto", "additional.jpg", "image/jpeg", new byte[]{7, 8, 9});
        mockMvc.perform(multipart("/responder/reports/{id}/status", firstReport.getId())
                        .file(triagePhoto)
                        .file(additionalTriagePhoto)
                        .param("status", "ANIMAL_SECURED")
                        .param("triageNotes", "Animal alert, minor paw injury.")
                        .param("missionReport", "Approached calmly, secured the dog with a lead, and moved it away from traffic.")
                        .param("rescuedAnimalSpecies", "Dog")
                        .param("rescuedAnimalEstimatedAge", "Adult, about 3 years")
                        .param("rescuedAnimalSex", "Female")
                        .param("rescuedAnimalMarkings", "Brown coat with white chest")
                        .param("rescuedAnimalCondition", "Alert, mild paw injury, able to walk")
                        .with(user("responder@example.com").roles("RESPONDER")).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/responder/dashboard")
                        .with(user("responder@example.com").roles("RESPONDER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("View rescue condition photo 1")))
                .andExpect(content().string(containsString("View rescue condition photo 2")));
        mockMvc.perform(post("/responder/reports/{id}/status", firstReport.getId())
                        .with(user("responder@example.com").roles("RESPONDER")).with(csrf())
                        .param("status", "TRANSPORTING_TO_SHELTER")
                        .param("missionReport", "Transported the dog in a secured carrier; condition remained stable."))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/responder/reports/{id}/status", firstReport.getId())
                        .with(user("responder@example.com").roles("RESPONDER")).with(csrf())
                        .param("status", "RESOLVED")
                        .param("missionReport", "Shelter staff examined the dog and accepted the transfer for treatment.")
                        .param("handoverRecipient", "Shelter staff")
                        .param("handoverNotes", "Animal accepted for treatment."))
                .andExpect(status().is3xxRedirection());
        assertThat(incidentRepository.findById(firstReport.getId()).orElseThrow().getStatus())
                .isEqualTo(IncidentStatus.RESOLVED);
        IncidentDeployment completedDeployment = operationsService.responderDeployments("responder@example.com").stream()
                .filter(deployment -> deployment.getId().equals(firstDeployment.getId()))
                .findFirst()
                .orElseThrow();
        assertThat(completedDeployment.getStatus()).isEqualTo(IncidentDeploymentStatus.COMPLETED);
        assertThat(completedDeployment.getTriageNotes()).contains("minor paw injury");
        assertThat(completedDeployment.getConditionPhotoData()).containsExactly(4, 5, 6);
        assertThat(completedDeployment.getAdditionalConditionPhotos()).hasSize(1);
        var additionalPhoto = completedDeployment.getAdditionalConditionPhotos().get(0);
        assertThat(additionalPhoto.getPhotoData()).containsExactly(7, 8, 9);
        mockMvc.perform(get("/responder/dashboard")
                        .with(user("responder@example.com").roles("RESPONDER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("View rescue condition photo 1")))
                .andExpect(content().string(containsString("View rescue condition photo 2")));
        mockMvc.perform(get("/responder/deployments/{id}/condition-photos/{photoId}",
                        completedDeployment.getId(), additionalPhoto.getId())
                        .with(user("responder@example.com").roles("RESPONDER")))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"))
                .andExpect(content().bytes(new byte[]{7, 8, 9}));
        mockMvc.perform(get("/responder/deployments/{id}/condition-photos/{photoId}",
                        completedDeployment.getId(), additionalPhoto.getId())
                        .with(user("responder-two@example.com").roles("RESPONDER")))
                .andExpect(status().isForbidden());
        assertThat(completedDeployment.getShelterDestination()).isEqualTo("Central Animal Shelter");
        assertThat(completedDeployment.getHandedOverAt()).isNotNull();
        assertThat(completedDeployment.getRescuedAnimalSpecies()).isEqualTo("Dog");
        assertThat(completedDeployment.getRescuedAnimalEstimatedAge()).isEqualTo("Adult, about 3 years");
        assertThat(completedDeployment.getRescuedAnimalSex()).isEqualTo("Female");
        assertThat(completedDeployment.getRescuedAnimalMarkings()).isEqualTo("Brown coat with white chest");
        assertThat(completedDeployment.getRescuedAnimalCondition()).contains("mild paw injury");
        assertThat(completedDeployment.getMissionReports())
                .extracting(report -> report.getStatus())
                .containsExactly(
                        IncidentStatus.EN_ROUTE,
                        IncidentStatus.ANIMAL_SECURED,
                        IncidentStatus.TRANSPORTING_TO_SHELTER,
                        IncidentStatus.RESOLVED);
        assertThat(completedDeployment.getMissionReports())
                .extracting(report -> report.getReportText())
                .contains("Approached calmly, secured the dog with a lead, and moved it away from traffic.");
        mockMvc.perform(get("/partner/deployments").with(user("partner@example.com").roles("PARTNER_ORG")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Rescue process reports")))
                .andExpect(content().string(containsString("Brown coat with white chest")))
                .andExpect(content().string(containsString("Destination: Central Animal Shelter")));
        mockMvc.perform(get("/responder/dashboard").with(user("responder@example.com").roles("RESPONDER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Central Animal Shelter ·")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("name=\"shelterDestination\""))));
        assertThat(responderQueueRepository.findAllByOrderByQueuePositionAsc())
                .extracting(ResponderQueueEntry::getResponderEmail)
                .containsExactly("responder-two@example.com", "responder@example.com");
        mockMvc.perform(get("/responder/dashboard")
                        .with(user("responder-two@example.com").roles("RESPONDER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Required reason for declining")))
                .andExpect(content().string(containsString(
                        "confirm('Are you sure you want to decline this deployment?')")));

        var emptyDecline = mockMvc.perform(post("/responder/deployments/{id}/decline", secondDeployment.getId())
                        .with(user("responder-two@example.com").roles("RESPONDER")).with(csrf())
                        .param("note", "   "))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        assertThat(emptyDecline.getFlashMap().get("errorMessage"))
                .isEqualTo("Please provide a reason for declining this deployment.");
        assertThat(incidentDeploymentRepository.findById(secondDeployment.getId()).orElseThrow().getStatus())
                .isEqualTo(IncidentDeploymentStatus.AWAITING_RESPONSE);
        assertThat(responderQueueRepository.findAllByOrderByQueuePositionAsc())
                .extracting(ResponderQueueEntry::getResponderEmail)
                .containsExactly("responder-two@example.com", "responder@example.com");

        mockMvc.perform(post("/responder/deployments/{id}/decline", secondDeployment.getId())
                        .with(user("responder-two@example.com").roles("RESPONDER")).with(csrf())
                        .param("note", "  Outside my available area.  "))
                .andExpect(status().is3xxRedirection());
        IncidentDeployment declinedDeployment = incidentDeploymentRepository.findById(secondDeployment.getId())
                .orElseThrow();
        assertThat(declinedDeployment.getStatus()).isEqualTo(IncidentDeploymentStatus.DECLINED);
        assertThat(declinedDeployment.getResponseNote()).isEqualTo("Outside my available area.");
        mockMvc.perform(get("/responder/dashboard")
                        .with(user("responder-two@example.com").roles("RESPONDER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<th>Reason for declining</th>")))
                .andExpect(content().string(containsString("Outside my available area.")));
        assertThat(incidentRepository.findById(secondReport.getId()).orElseThrow().getStatus())
                .isEqualTo(IncidentStatus.PENDING);
        assertThat(responderQueueRepository.findAllByOrderByQueuePositionAsc())
                .extracting(ResponderQueueEntry::getResponderEmail)
                .containsExactly("responder@example.com", "responder-two@example.com");

        mockMvc.perform(post("/partner/incidents/{id}/deploy", secondReport.getId())
                        .with(user("partner@example.com").roles("PARTNER_ORG")).with(csrf())
                        .param("shelterDestination", "City Veterinary Clinic"))
                .andExpect(status().is3xxRedirection());
        assertThat(incidentDeploymentRepository.findByIncident_IdOrderByCreatedAtDesc(secondReport.getId()))
                .extracting(IncidentDeployment::getResponderEmail)
                .containsExactly("responder@example.com", "responder-two@example.com");
    }

    @Test
    void partnerDispatchUsesQueueOrderRegardlessOfIncidentLocation() throws Exception {
        IncidentReport report = incidentRepository.save(new IncidentReport(
                "citizen@example.com", "Citizen", "Stray dog", -75.0, -160.0, null, null));
        mockMvc.perform(get("/partner/responders").with(user("partner@example.com").roles("PARTNER_ORG")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Assignments are based on queue order, not responder location.")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Coverage area"))));

        mockMvc.perform(post("/partner/incidents/{id}/deploy", report.getId())
                        .with(user("partner@example.com").roles("PARTNER_ORG")).with(csrf())
                        .param("shelterDestination", "Regional Animal Shelter"))
                .andExpect(status().is3xxRedirection());
        IncidentDeployment deployment = incidentDeploymentRepository
                .findByIncident_IdOrderByCreatedAtDesc(report.getId()).get(0);
        assertThat(deployment.getResponderEmail()).isEqualTo("responder@example.com");
    }

    @Test
    void partnerCanRepairMissingDestinationOnAnExistingDeployment() throws Exception {
        IncidentReport report = incidentRepository.save(new IncidentReport(
                "citizen@example.com", "Citizen", "Injured cat", 14.5, 120.9, null, null));
        IncidentDeployment legacyDeployment = incidentDeploymentRepository.save(new IncidentDeployment(
                report, "responder@example.com", "Responder", "partner@example.com", null));
        mockMvc.perform(post("/responder/deployments/{id}/accept", legacyDeployment.getId())
                        .with(user("responder@example.com").roles("RESPONDER")).with(csrf()))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/responder/dashboard").with(user("responder@example.com").roles("RESPONDER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("The partner organization still needs to assign your shelter or clinic destination.")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("name=\"shelterDestination\""))));

        mockMvc.perform(post("/partner/deployments/{id}/destination", legacyDeployment.getId())
                        .with(user("partner@example.com").roles("PARTNER_ORG"))
                        .with(csrf())
                        .param("shelterDestination", "Municipal Animal Shelter"))
                .andExpect(status().is3xxRedirection());

        assertThat(incidentDeploymentRepository.findById(legacyDeployment.getId()).orElseThrow()
                .getShelterDestination()).isEqualTo("Municipal Animal Shelter");
        mockMvc.perform(get("/responder/dashboard").with(user("responder@example.com").roles("RESPONDER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Municipal Animal Shelter")));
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
        assertThat(animalRepository.findAll().get(0).getShelterAccountId())
                .isEqualTo(accountRepository.findByEmail("shelter@example.com").orElseThrow().getId());
        mockMvc.perform(get("/shelter/dashboard").with(user("shelter@example.com").roles("SHELTER_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(org.hamcrest.Matchers.containsString("Good with children")));
    }

    @Test
    void shelterIntakeCapturesIdentityLegalHoldCustodyAndPhoto() throws Exception {
        MockMultipartFile intakePhoto = new MockMultipartFile(
                "intakePhoto", "intake.jpg", "image/jpeg", new byte[]{1, 2, 3});
        mockMvc.perform(multipart("/shelter/intake")
                        .file(intakePhoto)
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN"))
                        .with(csrf())
                        .param("name", "Miso")
                        .param("species", "Cat")
                        .param("source", "Found near the river")
                        .param("intakeDate", LocalDate.now().toString())
                        .param("vaccinationHistory", "Initial veterinary exam")
                        .param("microchipId", "chip-123")
                        .param("intakeNotes", "Found with a blue collar; owner contacted.")
                        .param("legalHoldUntil", LocalDate.now().plusDays(3).toString())
                        .param("currentLocation", "Isolation kennel 2")
                        .param("assignedCaregiver", "A. Santos"))
                .andExpect(status().is3xxRedirection());

        ShelterAnimal animal = animalRepository.findAll().get(0);
        assertThat(animal.getAnimalReference()).isEqualTo("RQP-" + animal.getId());
        assertThat(animal.getMicrochipId()).isEqualTo("CHIP-123");
        assertThat(animal.getIntakeNotes()).contains("owner contacted");
        assertThat(animal.getLegalHoldUntil()).isEqualTo(LocalDate.now().plusDays(3));
        assertThat(animal.getCurrentLocation()).isEqualTo("Isolation kennel 2");
        assertThat(animal.getAssignedCaregiver()).isEqualTo("A. Santos");
        assertThat(animal.getIntakePhotoData()).containsExactly(1, 2, 3);

        mockMvc.perform(get("/shelter/animals/{id}/photo", animal.getId())
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"))
                .andExpect(content().bytes(new byte[]{1, 2, 3}));

        var duplicateResult = mockMvc.perform(post("/shelter/intake")
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN"))
                        .with(csrf())
                        .param("name", "Another cat")
                        .param("species", "Cat")
                        .param("source", "Found")
                        .param("intakeDate", LocalDate.now().toString())
                        .param("microchipId", "chip-123"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        assertThat(duplicateResult.getFlashMap().get("errorMessage"))
                .isEqualTo("Enter a unique microchip ID of 64 characters or fewer.");
        assertThat(animalRepository.count()).isEqualTo(1);

        var listingResult = mockMvc.perform(post("/shelter/animals/{id}/availability", animal.getId())
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN"))
                        .with(csrf())
                        .param("available", "true"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        assertThat(listingResult.getFlashMap().get("errorMessage"))
                .isEqualTo("Animals under quarantine or legal hold cannot be listed.");
        assertThat(animalRepository.findById(animal.getId()).orElseThrow().isAvailable()).isFalse();
    }

    @Test
    void shelterDashboardScopesUpdatesAndRecordsDatedCareActivities() throws Exception {
        Long shelterId = accountRepository.findByEmail("shelter@example.com").orElseThrow().getId();
        Account otherShelter = accountRepository.save(new Account(
                "Other Shelter", "other-shelter@example.com",
                passwordEncoder.encode("a-strong-user-password"), AccountRole.SHELTER_ADMIN));

        ShelterAnimal ownedAnimal = new ShelterAnimal(
                "Owned Animal", "Dog", "Field unit", LocalDate.now(), null, "",
                List.of(), false);
        ownedAnimal.assignToShelter(shelterId);
        animalRepository.save(ownedAnimal);
        ShelterAnimal otherAnimal = new ShelterAnimal(
                "Private Animal", "Cat", "Other clinic", LocalDate.now(), null, "",
                List.of(), false);
        otherAnimal.assignToShelter(otherShelter.getId());
        animalRepository.save(otherAnimal);
        ShelterAnimal legacyAnimal = animalRepository.save(new ShelterAnimal(
                "Unassigned Animal", "Dog", "Legacy intake", LocalDate.now(), null, "",
                List.of(), false));
        adoptionRepository.save(new AdoptionApplication(
                "private-applicant@example.com", otherAnimal.getName(), otherAnimal.getId(),
                AdoptionType.ADOPTION, "Private application"));

        mockMvc.perform(get("/shelter/dashboard")
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Owned Animal")))
                .andExpect(content().string(containsString("Unassigned legacy animals")))
                .andExpect(content().string(containsString("Unassigned Animal")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Private Animal"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        containsString("private-applicant@example.com"))));

        mockMvc.perform(post("/shelter/animals/{id}/status", otherAnimal.getId())
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN"))
                        .with(csrf())
                        .param("status", "ADOPTED"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/shelter/animals/{id}/status", legacyAnimal.getId())
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN"))
                        .with(csrf())
                        .param("status", "RECLAIMED"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/shelter/animals/{id}/care", ownedAnimal.getId())
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN"))
                        .with(csrf())
                        .param("type", "FEEDING")
                        .param("notes", "Breakfast served; appetite normal.")
                        .param("currentLocation", "Kennel A-3")
                        .param("assignedCaregiver", "J. Lee"))
                .andExpect(status().is3xxRedirection());
        assertThat(shelterCareLogRepository.findAll()).singleElement().satisfies(log -> {
            assertThat(log.getType()).isEqualTo(ShelterCareType.FEEDING);
            assertThat(log.getNotes()).isEqualTo("Breakfast served; appetite normal.");
            assertThat(log.getRecordedBy()).isEqualTo("shelter@example.com");
            assertThat(log.getLocationSnapshot()).isEqualTo("Kennel A-3");
        });
        ShelterAnimal updatedAnimal = animalRepository.findById(ownedAnimal.getId()).orElseThrow();
        assertThat(updatedAnimal.getCurrentLocation()).isEqualTo("Kennel A-3");
        assertThat(updatedAnimal.getAssignedCaregiver()).isEqualTo("J. Lee");
        mockMvc.perform(post("/shelter/animals/{id}/care", otherAnimal.getId())
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN"))
                        .with(csrf())
                        .param("type", "MEDICAL")
                        .param("notes", "Should not be recorded"))
                .andExpect(status().isForbidden());

        var missingOutcomeNote = mockMvc.perform(post("/shelter/animals/{id}/status", ownedAnimal.getId())
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN"))
                        .with(csrf())
                        .param("status", "RECLAIMED"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        assertThat(missingOutcomeNote.getFlashMap().get("errorMessage"))
                .isEqualTo("Add an outcome note of 500 characters or fewer before closing the shelter record.");
        mockMvc.perform(post("/shelter/animals/{id}/status", ownedAnimal.getId())
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN"))
                        .with(csrf())
                        .param("status", "RECLAIMED")
                        .param("outcomeNote", "Reunited with verified owner."))
                .andExpect(status().is3xxRedirection());
        assertThat(animalRepository.findById(ownedAnimal.getId()).orElseThrow().getStatus())
                .isEqualTo(ShelterStatus.RECLAIMED);
        assertThat(shelterCareLogRepository.findAll())
                .anySatisfy(log -> assertThat(log.getNotes()).contains("Reunited with verified owner."));
    }

    @Test
    void welfareShelterInventoryShowsEachSheltersCapacityAndLegacyUnassignedAnimals() throws Exception {
        Account shelter = accountRepository.findByEmail("shelter@example.com").orElseThrow();
        Account secondShelter = accountRepository.save(new Account(
                "Harbor Shelter", "harbor@example.com",
                passwordEncoder.encode("a-strong-user-password"), AccountRole.SHELTER_ADMIN));

        mockMvc.perform(post("/shelter/capacity")
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN"))
                        .with(csrf())
                        .param("capacity", "2"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/shelter/intake")
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN"))
                        .with(csrf())
                        .param("name", "Miso")
                        .param("species", "Cat")
                        .param("source", "Field unit")
                        .param("intakeDate", LocalDate.now().toString())
                        .param("vaccinationHistory", "Initial exam completed"))
                .andExpect(status().is3xxRedirection());
        animalRepository.save(new ShelterAnimal(
                "Legacy animal", "Dog", "Legacy source", LocalDate.now(), null,
                "No records", List.of(), false));
        incidentRepository.save(new IncidentReport(
                "citizen@example.com", "Citizen", "Stray dog near park", 14.5, 120.9, null, null));

        mockMvc.perform(get("/partner/shelter").with(user("partner@example.com").roles("PARTNER_ORG")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Harbor Shelter")))
                .andExpect(content().string(containsString("Unassigned legacy inventory")))
                .andExpect(content().string(containsString("Assign a shelter to track availability")))
                .andExpect(content().string(containsString("1 space available")))
                .andExpect(content().string(containsString("1 animals")));

        mockMvc.perform(get("/partner/incidents").with(user("partner@example.com").roles("PARTNER_ORG")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"shelterId\"")))
                .andExpect(content().string(containsString(
                        "Shelter - 1/2 occupied, 1 available")))
                .andExpect(content().string(containsString(
                        "Harbor Shelter - 0/100 occupied, 100 available")));
        assertThat(shelter.getId()).isNotEqualTo(secondShelter.getId());
    }

    @Test
    void citizenCanFilterAnimalsByCompatibilityAndSubmitAnInquiry() throws Exception {
        ShelterAnimal animal = animalRepository.save(new ShelterAnimal(
                "Miso", "Cat", "Field unit", LocalDate.now().minusDays(2), null,
                "Vaccinations recorded", List.of(AnimalCompatibility.GOOD_WITH_CHILDREN), true));
        animal.assignToShelter(accountRepository.findByEmail("shelter@example.com").orElseThrow().getId());
        animalRepository.save(animal);
        mockMvc.perform(get("/user/adoption")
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
                        .param("status", "IN_REVIEW"))
                .andExpect(status().is3xxRedirection());
        var missingAgreement = mockMvc.perform(post("/shelter/applications/{id}/status", application.getId())
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN"))
                        .with(csrf())
                        .param("status", "APPROVED"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        assertThat(missingAgreement.getFlashMap().get("errorMessage"))
                .isEqualTo("Enter the signed placement agreement reference before approving this application.");
        assertThat(animalRepository.findById(animal.getId()).orElseThrow().getStatus())
                .isEqualTo(ShelterStatus.IN_CARE);
        mockMvc.perform(post("/shelter/applications/{id}/status", application.getId())
                        .with(user("shelter@example.com").roles("SHELTER_ADMIN"))
                        .with(csrf())
                        .param("status", "APPROVED")
                        .param("placementAgreementReference", "AGREEMENT-2026-001"))
                .andExpect(status().is3xxRedirection());
        assertThat(adoptionRepository.findById(application.getId()).orElseThrow()
                .getPlacementAgreementReference()).isEqualTo("AGREEMENT-2026-001");
        assertThat(shelterCareLogRepository.findAll())
                .anySatisfy(log -> assertThat(log.getNotes()).contains("AGREEMENT-2026-001"));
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

        mockMvc.perform(get("/user/adoption")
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
    void assignedStaffRoleControlsNextLoginAndDashboardAccess() throws Exception {
        List<AccountRole> staffRoles = List.of(
                AccountRole.RESPONDER, AccountRole.PARTNER_ORG, AccountRole.SHELTER_ADMIN);
        List<String> dashboardPaths = List.of(
                "/responder/dashboard", "/partner/dashboard", "/shelter/dashboard");
        List<String> dashboardViews = List.of(
                "responder-dashboard", "partner-dashboard", "shelter-dashboard");

        for (int index = 0; index < staffRoles.size(); index++) {
            AccountRole role = staffRoles.get(index);
            String dashboardPath = dashboardPaths.get(index);
            mockMvc.perform(post("/admin/accounts/role")
                            .with(user("admin@example.com").roles("SUPERADMIN"))
                            .with(csrf())
                            .param("email", "citizen@example.com")
                            .param("role", role.name()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/dashboard"));

            var loginResult = mockMvc.perform(post("/login")
                            .with(csrf())
                            .param("email", "citizen@example.com")
                            .param("password", "a-strong-user-password"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl(dashboardPath))
                    .andReturn();

            MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
            assertThat(session).isNotNull();
            mockMvc.perform(get(dashboardPath).session(session))
                    .andExpect(status().isOk())
                    .andExpect(view().name(dashboardViews.get(index)));
        }
    }

    @Test
    void systemAdministratorCanArchiveAndRestoreAccounts() throws Exception {
        Account citizen = accountRepository.findByEmail("citizen@example.com").orElseThrow();

        mockMvc.perform(post("/admin/accounts/{id}/archive", citizen.getId())
                        .with(user("admin@example.com").roles("SUPERADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));

        Account archived = accountRepository.findById(citizen.getId()).orElseThrow();
        assertThat(archived.isArchived()).isTrue();
        assertThat(mockMvc.perform(get("/admin/dashboard")
                        .with(user("admin@example.com").roles("SUPERADMIN")))
                .andReturn().getResponse().getContentAsString()).contains("ARCHIVED");

        mockMvc.perform(post("/admin/accounts/{id}/restore", citizen.getId())
                        .with(user("admin@example.com").roles("SUPERADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));

        assertThat(accountRepository.findById(citizen.getId()).orElseThrow().isArchived()).isFalse();
    }

    @Test
    void archivedAccountCannotSignInAndAdministratorCanPermanentlyDeleteAccount() throws Exception {
        Account citizen = accountRepository.findByEmail("citizen@example.com").orElseThrow();

        mockMvc.perform(post("/admin/accounts/{id}/archive", citizen.getId())
                        .with(user("admin@example.com").roles("SUPERADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "citizen@example.com")
                        .param("password", "a-strong-user-password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));

        mockMvc.perform(post("/admin/accounts/{id}/delete", citizen.getId())
                        .with(user("admin@example.com").roles("SUPERADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));

        assertThat(accountRepository.findById(citizen.getId())).isEmpty();
    }

    @Test
    void administratorCannotDeleteSelfOrRemoveLastSystemAdministrator() throws Exception {
        Account admin = accountRepository.findByEmail("admin@example.com").orElseThrow();
        Account citizen = accountRepository.findByEmail("citizen@example.com").orElseThrow();

        mockMvc.perform(post("/admin/accounts/{id}/delete", admin.getId())
                        .with(user("admin@example.com").roles("SUPERADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/admin/accounts/{id}/archive", admin.getId())
                        .with(user("admin@example.com").roles("SUPERADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/admin/accounts/{id}/delete", citizen.getId())
                        .with(user("citizen@example.com").roles("USER"))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        assertThat(accountRepository.findById(admin.getId())).isPresent();
        assertThat(accountRepository.findById(citizen.getId())).isPresent();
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
    void newlyCreatedStaffAccountsCanSignInToTheirRoleDashboards() throws Exception {
        List<AccountRole> staffRoles = List.of(
                AccountRole.RESPONDER, AccountRole.SHELTER_ADMIN, AccountRole.PARTNER_ORG);
        List<String> dashboardPaths = List.of(
                "/responder/dashboard", "/shelter/dashboard", "/partner/dashboard");
        List<String> dashboardViews = List.of(
                "responder-dashboard", "shelter-dashboard", "partner-dashboard");

        for (int index = 0; index < staffRoles.size(); index++) {
            AccountRole role = staffRoles.get(index);
            String email = role.name().toLowerCase(java.util.Locale.ROOT) + "@created.example.com";
            String password = "staff-password-" + index;
            String dashboardPath = dashboardPaths.get(index);

            mockMvc.perform(post("/admin/accounts")
                            .with(user("admin@example.com").roles("SUPERADMIN"))
                            .with(csrf())
                            .param("name", role.name())
                            .param("email", email)
                            .param("password", password)
                            .param("role", role.name()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/dashboard"));

            var loginResult = mockMvc.perform(post("/login")
                            .with(csrf())
                            .param("email", email)
                            .param("password", password))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl(dashboardPath))
                    .andReturn();

            MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
            assertThat(session).isNotNull();
            mockMvc.perform(get(dashboardPath).session(session))
                    .andExpect(status().isOk())
                    .andExpect(view().name(dashboardViews.get(index)));
        }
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
        mockMvc.perform(get("/partner/programs").with(user("partner@example.com").roles("PARTNER_ORG")))
                .andExpect(status().isOk())
                .andExpect(view().name("partner-dashboard"))
                .andExpect(content().string(containsString("Regional rescue and community programs")))
                .andExpect(content().string(containsString("North district clinic")));
    }

    @Test
    void partnerCanManageFosterPlacementVolunteerAndSharedAidWorkflows() throws Exception {
        mockMvc.perform(post("/partner/foster-caregivers")
                        .with(user("partner@example.com").roles("PARTNER_ORG"))
                        .with(csrf())
                        .param("name", "Jordan Lee")
                        .param("contactEmail", "jordan@example.com")
                        .param("location", "North district")
                        .param("capacity", "1"))
                .andExpect(status().is3xxRedirection());
        var caregiver = fosterCaregiverRepository.findAll().get(0);
        assertThat(caregiver.isVerified()).isFalse();
        ShelterAnimal quarantinedAnimal = animalRepository.save(new ShelterAnimal(
                "Pip", "Cat", "Municipal shelter", LocalDate.now(),
                LocalDate.now().plusDays(2), "Under observation", List.of(), true));
        mockMvc.perform(post("/partner/foster-assignments")
                        .with(user("partner@example.com").roles("PARTNER_ORG"))
                        .with(csrf())
                        .param("caregiverId", caregiver.getId().toString())
                        .param("animalId", quarantinedAnimal.getId().toString()))
                .andExpect(status().is3xxRedirection());
        assertThat(fosterAssignmentRepository.findAll()).isEmpty();
        mockMvc.perform(post("/partner/foster-caregivers/{id}/verification", caregiver.getId())
                        .with(user("partner@example.com").roles("PARTNER_ORG"))
                        .with(csrf())
                        .param("verified", "true"))
                .andExpect(status().is3xxRedirection());
        assertThat(fosterCaregiverRepository.findById(caregiver.getId()).orElseThrow().isVerified()).isTrue();

        ShelterAnimal animal = animalRepository.save(new ShelterAnimal(
                "Poppy", "Dog", "Municipal shelter", LocalDate.now(), null,
                "Cleared by medical team", List.of(), true));
        mockMvc.perform(post("/partner/foster-assignments")
                        .with(user("partner@example.com").roles("PARTNER_ORG"))
                        .with(csrf())
                        .param("caregiverId", caregiver.getId().toString())
                        .param("animalId", animal.getId().toString()))
                .andExpect(status().is3xxRedirection());
        assertThat(fosterAssignmentRepository.findAll()).hasSize(1);
        assertThat(animalRepository.findById(animal.getId()).orElseThrow().getStatus())
                .isEqualTo(ShelterStatus.FOSTERED);
        ShelterAnimal secondAnimal = animalRepository.save(new ShelterAnimal(
                "Clover", "Cat", "Municipal shelter", LocalDate.now(), null,
                "Cleared by medical team", List.of(), true));
        mockMvc.perform(post("/partner/foster-assignments")
                        .with(user("partner@example.com").roles("PARTNER_ORG"))
                        .with(csrf())
                        .param("caregiverId", caregiver.getId().toString())
                        .param("animalId", secondAnimal.getId().toString()))
                .andExpect(status().is3xxRedirection());
        assertThat(fosterAssignmentRepository.findAll()).hasSize(1);
        assertThat(animalRepository.findById(secondAnimal.getId()).orElseThrow().getStatus())
                .isEqualTo(ShelterStatus.IN_CARE);
        var assignment = fosterAssignmentRepository.findAll().get(0);
        mockMvc.perform(post("/partner/foster-assignments/{id}/complete", assignment.getId())
                        .with(user("partner@example.com").roles("PARTNER_ORG"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(fosterAssignmentRepository.findById(assignment.getId()).orElseThrow().getStatus())
                .isEqualTo("COMPLETED");
        assertThat(animalRepository.findById(animal.getId()).orElseThrow().getStatus())
                .isEqualTo(ShelterStatus.IN_CARE);

        mockMvc.perform(post("/partner/volunteers")
                        .with(user("partner@example.com").roles("PARTNER_ORG"))
                        .with(csrf())
                        .param("name", "Alex Kim")
                        .param("email", "alex@example.com")
                        .param("phone", "555-0101")
                        .param("interests", "Transport and adoption events"))
                .andExpect(status().is3xxRedirection());
        var volunteer = partnerVolunteerRepository.findAll().get(0);
        assertThat(volunteer.getStatus()).isEqualTo("PENDING");
        mockMvc.perform(post("/partner/volunteers/{id}/status", volunteer.getId())
                        .with(user("partner@example.com").roles("PARTNER_ORG"))
                        .with(csrf())
                        .param("status", "ACTIVE"))
                .andExpect(status().is3xxRedirection());
        assertThat(partnerVolunteerRepository.findById(volunteer.getId()).orElseThrow().getStatus())
                .isEqualTo("ACTIVE");

        mockMvc.perform(post("/partner/aid")
                        .with(user("partner@example.com").roles("PARTNER_ORG"))
                        .with(csrf())
                        .param("direction", "NEED")
                        .param("category", "Medical supplies")
                        .param("item", "First-aid kits")
                        .param("quantity", "20 kits")
                        .param("location", "North district")
                        .param("details", "Contact partner@example.com"))
                .andExpect(status().is3xxRedirection());
        var listing = sharedAidListingRepository.findAll().get(0);
        assertThat(listing.getStatus()).isEqualTo("OPEN");
        mockMvc.perform(post("/partner/aid/{id}/status", listing.getId())
                        .with(user("partner@example.com").roles("PARTNER_ORG"))
                        .with(csrf())
                        .param("status", "RESOLVED"))
                .andExpect(status().is3xxRedirection());
        assertThat(sharedAidListingRepository.findById(listing.getId()).orElseThrow().getStatus())
                .isEqualTo("RESOLVED");

        mockMvc.perform(post("/partner/programs")
                        .with(user("partner@example.com").roles("PARTNER_ORG"))
                        .with(csrf())
                        .param("type", "ADOPTION_DRIVE")
                        .param("title", "North district adoption day")
                        .param("scheduledFor", LocalDate.now().plusDays(14).toString())
                        .param("details", "Volunteer and shelter coordination"))
                .andExpect(status().is3xxRedirection());
        assertThat(programRepository.findAll()).anySatisfy(program ->
                assertThat(program.getScheduledFor()).isEqualTo(LocalDate.now().plusDays(14)));
        mockMvc.perform(get("/partner/foster-care")
                        .with(user("partner@example.com").roles("PARTNER_ORG")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Jordan Lee")))
                .andExpect(content().string(containsString("Poppy")));
        mockMvc.perform(get("/partner/volunteers")
                        .with(user("partner@example.com").roles("PARTNER_ORG")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Alex Kim")));
        mockMvc.perform(get("/partner/aid")
                        .with(user("partner@example.com").roles("PARTNER_ORG")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("First-aid kits")));
        mockMvc.perform(get("/partner/programs")
                        .with(user("partner@example.com").roles("PARTNER_ORG")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("North district adoption day")));
    }

    @Test
    void rolesCannotAccessOtherRoleDashboards() throws Exception {
        mockMvc.perform(get("/responder/dashboard").with(user("citizen@example.com").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/dashboard").with(user("partner@example.com").roles("PARTNER_ORG")))
                .andExpect(status().isForbidden());
    }
}
