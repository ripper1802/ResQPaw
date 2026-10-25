package com.resqpaw.web;

import com.resqpaw.account.AccountService;
import com.resqpaw.account.AccountRole;
import com.resqpaw.account.AccountRegistrationForm;
import com.resqpaw.operations.AdoptionStatus;
import com.resqpaw.operations.AdoptionType;
import com.resqpaw.operations.AnimalCompatibility;
import com.resqpaw.operations.IncidentStatus;
import com.resqpaw.operations.OperationsService;
import com.resqpaw.operations.ShelterStatus;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.validation.BindingResult;
import jakarta.validation.Valid;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@Controller
public class OperationsController {

    private final OperationsService operationsService;
    private final AccountService accountService;
    private final AdminDashboardService adminDashboardService;

    public OperationsController(
            OperationsService operationsService,
            AccountService accountService,
            AdminDashboardService adminDashboardService) {
        this.operationsService = operationsService;
        this.accountService = accountService;
        this.adminDashboardService = adminDashboardService;
    }

    @GetMapping("/responder/dashboard")
    public String responderDashboard(
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude,
            Model model) {
        model.addAttribute("nearbyIncidents", operationsService.nearbyIncidents(latitude, longitude));
        model.addAttribute("latitude", latitude);
        model.addAttribute("longitude", longitude);
        return "responder-dashboard";
    }

    @GetMapping("/user/reports/{id}/photo")
    public ResponseEntity<byte[]> citizenReportPhoto(
            @PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        return reportPhoto(operationsService.findCitizenIncident(id, userDetails.getUsername()));
    }

    @GetMapping("/responder/reports/{id}/photo")
    public ResponseEntity<byte[]> responderReportPhoto(@PathVariable Long id) {
        return reportPhoto(operationsService.findIncident(id));
    }

    @PostMapping("/responder/reports/{id}/status")
    public String updateIncidentStatus(
            @PathVariable Long id,
            @RequestParam IncidentStatus status,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.updateIncidentStatus(id, status);
            redirectAttributes.addFlashAttribute("successMessage", "Dispatch status updated.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/responder/dashboard";
    }

    @GetMapping("/shelter/dashboard")
    public String shelterDashboard(Model model) {
        model.addAttribute("animals", operationsService.allShelterAnimals());
        model.addAttribute("applications", operationsService.allApplications());
        model.addAttribute("occupancy", operationsService.shelterOccupancy());
        model.addAttribute("capacity", operationsService.shelterCapacity());
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("compatibilityOptions", AnimalCompatibility.values());
        model.addAttribute("shelterStatuses", ShelterStatus.values());
        return "shelter-dashboard";
    }

    @PostMapping("/shelter/intake")
    public String intakeAnimal(
            @RequestParam String name,
            @RequestParam String species,
            @RequestParam String source,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate intakeDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate quarantineUntil,
            @RequestParam(defaultValue = "") String vaccinationHistory,
            @RequestParam(required = false) List<AnimalCompatibility> compatibilityTags,
            @RequestParam(defaultValue = "false") boolean available,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.intakeAnimal(
                    name, species, source, intakeDate, quarantineUntil, vaccinationHistory,
                    compatibilityTags, available);
            redirectAttributes.addFlashAttribute("successMessage", "Animal intake recorded.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/shelter/dashboard";
    }

    @PostMapping("/shelter/animals/{id}/medical")
    public String updateMedicalRecord(
            @PathVariable Long id,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate quarantineUntil,
            @RequestParam(defaultValue = "") String vaccinationHistory,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.updateMedicalRecord(id, quarantineUntil, vaccinationHistory);
            redirectAttributes.addFlashAttribute("successMessage", "Medical record updated.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/shelter/dashboard";
    }

    @PostMapping("/shelter/animals/{id}/availability")
    public String updateAvailability(
            @PathVariable Long id,
            @RequestParam boolean available,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.updateAnimalAvailability(id, available);
            redirectAttributes.addFlashAttribute("successMessage", "Adoption availability updated.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/shelter/dashboard";
    }

    @PostMapping("/shelter/animals/{id}/status")
    public String updateShelterStatus(
            @PathVariable Long id,
            @RequestParam ShelterStatus status,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.updateShelterStatus(id, status);
            redirectAttributes.addFlashAttribute("successMessage", "Shelter placement status updated.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/shelter/dashboard";
    }

    @PostMapping("/shelter/applications/{id}/status")
    public String updateAdoptionStatus(
            @PathVariable Long id,
            @RequestParam AdoptionStatus status,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.updateAdoptionStatus(id, status);
            redirectAttributes.addFlashAttribute("successMessage", "Application decision recorded.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/shelter/dashboard";
    }

    @GetMapping("/partner/dashboard")
    public String partnerDashboard(Model model) {
        model.addAttribute("programs", operationsService.allPartnerPrograms());
        model.addAttribute("incidents", operationsService.allIncidents());
        model.addAttribute("animals", operationsService.allShelterAnimals());
        return "partner-dashboard";
    }

    @PostMapping("/partner/programs")
    public String createPartnerProgram(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam String type,
            @RequestParam String title,
            @RequestParam String details,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.createPartnerProgram(userDetails.getUsername(), type, title, details);
            redirectAttributes.addFlashAttribute("successMessage", "Coordination program created.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/partner/dashboard";
    }

    @PostMapping("/partner/programs/{id}/status")
    public String updatePartnerProgramStatus(
            @PathVariable Long id,
            @RequestParam String status,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.updatePartnerProgramStatus(id, status);
            redirectAttributes.addFlashAttribute("successMessage", "Program status updated.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/partner/dashboard";
    }

    @PostMapping("/user/reports")
    public String submitIncident(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam String description,
            @RequestParam double latitude,
            @RequestParam double longitude,
            @RequestParam(required = false) MultipartFile photo,
            RedirectAttributes redirectAttributes) throws IOException {
        try {
            operationsService.submitIncident(
                    userDetails.getUsername(), description, latitude, longitude, photo);
            redirectAttributes.addFlashAttribute("successMessage", "Your incident report was submitted.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/user/dashboard";
    }

    @PostMapping("/user/adoptions")
    public String submitAdoption(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam Long animalId,
            @RequestParam AdoptionType type,
            @RequestParam String compatibilityNotes,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.submitAdoption(
                    userDetails.getUsername(), animalId, type, compatibilityNotes);
            redirectAttributes.addFlashAttribute("successMessage", "Your inquiry was sent to the shelter.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/user/dashboard";
    }

    @PostMapping("/admin/accounts/role")
    public String assignRole(
            @RequestParam String email,
            @RequestParam AccountRole role,
            @AuthenticationPrincipal UserDetails admin,
            RedirectAttributes redirectAttributes) {
        try {
            accountService.assignRole(email, role, admin.getUsername());
            redirectAttributes.addFlashAttribute("successMessage", "Account role updated and logged.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        } catch (IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", "The account could not be found.");
        }
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/admin/accounts")
    public String createStaffAccount(
            @Valid @ModelAttribute("staffAccountForm") AccountRegistrationForm form,
            BindingResult bindingResult,
            @RequestParam AccountRole role,
            @AuthenticationPrincipal UserDetails admin,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (role == AccountRole.USER) {
            bindingResult.rejectValue("email", "role", "Citizen accounts must use public registration.");
        }
        if (form.getPassword() != null && form.getPassword().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            bindingResult.rejectValue("password", "size", "The password must use 72 UTF-8 bytes or fewer.");
        }
        if (bindingResult.hasErrors()) {
            populateAdminDashboard(model);
            model.addAttribute("staffAccountForm", form);
            model.addAttribute("staffAccountRole", role);
            return "admin-dashboard";
        }
        try {
            accountService.createAccount(form, role, admin.getUsername());
            redirectAttributes.addFlashAttribute("successMessage", "Staff account created and role assignment logged.");
            return "redirect:/admin/dashboard";
        } catch (com.resqpaw.account.DuplicateEmailException exception) {
            bindingResult.rejectValue("email", "duplicate", "An account with this email already exists.");
            populateAdminDashboard(model);
            model.addAttribute("staffAccountForm", form);
            model.addAttribute("staffAccountRole", role);
            return "admin-dashboard";
        } catch (IllegalArgumentException exception) {
            bindingResult.reject("role", exception.getMessage());
            populateAdminDashboard(model);
            model.addAttribute("staffAccountForm", form);
            model.addAttribute("staffAccountRole", role);
            return "admin-dashboard";
        }
    }

    private void populateAdminDashboard(Model model) {
        adminDashboardService.populate(model);
    }

    private ResponseEntity<byte[]> reportPhoto(com.resqpaw.operations.IncidentReport report) {
        if (report.getPhotoData() == null) {
            return ResponseEntity.notFound().build();
        }
        MediaType contentType = MediaType.parseMediaType(report.getPhotoContentType());
        return ResponseEntity.ok()
                .header("X-Content-Type-Options", "nosniff")
                .contentType(contentType)
                .body(report.getPhotoData());
    }
}
