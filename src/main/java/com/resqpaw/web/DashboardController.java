package com.resqpaw.web;

import com.resqpaw.account.Account;
import com.resqpaw.account.AccountProfileForm;
import com.resqpaw.account.AccountService;
import com.resqpaw.account.AccountRegistrationForm;
import com.resqpaw.account.DuplicateEmailException;
import com.resqpaw.account.InvalidCurrentPasswordException;
import com.resqpaw.operations.AnimalCompatibility;
import com.resqpaw.operations.ForumCategory;
import com.resqpaw.operations.IncidentType;
import com.resqpaw.operations.IncidentUrgency;
import com.resqpaw.operations.LostFoundStatus;
import com.resqpaw.operations.OperationsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@Controller
public class DashboardController {

    private final AccountService accountService;
    private final OperationsService operationsService;
    private final AdminDashboardService adminDashboardService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    public DashboardController(
            AccountService accountService,
            OperationsService operationsService,
            AdminDashboardService adminDashboardService,
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository) {
        this.accountService = accountService;
        this.operationsService = operationsService;
        this.adminDashboardService = adminDashboardService;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication) {
        return switch (accountService.findByEmail(authentication.getName()).getRole()) {
            case RESPONDER -> "redirect:/responder/dashboard";
            case SHELTER_ADMIN -> "redirect:/shelter/dashboard";
            case PARTNER_ORG -> "redirect:/partner/dashboard";
            case SUPERADMIN -> "redirect:/admin/dashboard";
            case USER -> "redirect:/user/dashboard";
        };
    }

    @GetMapping("/user/dashboard")
    public String userDashboard(
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {
        return renderCitizenPage("home", userDetails, model, false, null);
    }

    @GetMapping("/user/incidents")
    public String citizenIncidents(
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {
        return renderCitizenPage("incidents", userDetails, model, false, null);
    }

    @GetMapping("/user/adoption")
    public String citizenAdoption(
            @RequestParam(required = false) java.util.List<AnimalCompatibility> compatibility,
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {
        return renderCitizenPage("adoption", userDetails, model, false, compatibility);
    }

    @GetMapping("/user/lost-found")
    public String citizenLostFound(
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {
        return renderCitizenPage("lost-found", userDetails, model, false, null);
    }

    @GetMapping("/user/profile")
    public String citizenProfile(
            @RequestParam(required = false) String updated,
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {
        return renderCitizenPage("profile", userDetails, model, updated != null, null);
    }

    private String renderCitizenPage(
            String currentPage,
            UserDetails userDetails,
            Model model,
            boolean updated,
            java.util.List<AnimalCompatibility> compatibility) {
        Account account = accountService.findByEmail(userDetails.getUsername());
        AccountProfileForm profileForm = new AccountProfileForm();
        profileForm.setName(account.getName());
        profileForm.setEmail(account.getEmail());
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("currentAccount", account);
        model.addAttribute("account", account);
        model.addAttribute("profileForm", profileForm);
        model.addAttribute("updated", updated && currentPage.equals("profile"));
        switch (currentPage) {
            case "incidents" -> {
                model.addAttribute("incidents", operationsService.citizenReports(account.getEmail()));
                model.addAttribute("incidentTypes", IncidentType.values());
                model.addAttribute("incidentUrgencies", IncidentUrgency.values());
            }
            case "adoption" -> {
                model.addAttribute("availableAnimals", operationsService.recommendedAnimals(account, compatibility));
                model.addAttribute("compatibilityOptions", AnimalCompatibility.values());
                model.addAttribute("applications", operationsService.citizenApplications(account.getEmail()));
                model.addAttribute("forumPosts", operationsService.recentForumPosts());
                model.addAttribute("forumCategories", ForumCategory.values());
            }
            case "lost-found" -> {
                model.addAttribute("lostFoundPets", operationsService.lostFoundPets());
                model.addAttribute("lostFoundStatuses", java.util.List.of(LostFoundStatus.LOST, LostFoundStatus.FOUND));
                model.addAttribute("today", LocalDate.now());
            }
            default -> {
            }
        }
        return "user-dashboard";
    }

    @PostMapping("/user/preferences")
    public String updatePetPreferences(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) String species,
            @RequestParam(required = false) String ageGroup,
            @RequestParam(required = false) String size,
            @RequestParam(required = false) String breed,
            @RequestParam(required = false) String temperament,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.updatePetPreferences(
                    userDetails.getUsername(), species, ageGroup, size, breed, temperament);
            redirectAttributes.addFlashAttribute("successMessage", "Your pet preferences were saved.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/user/adoption";
    }

    @PostMapping("/user/profile")
    public String updateProfile(
            @Valid @ModelAttribute("profileForm") AccountProfileForm profileForm,
            BindingResult bindingResult,
            @AuthenticationPrincipal UserDetails userDetails,
            Model model,
            RedirectAttributes redirectAttributes,
            HttpServletRequest request,
            HttpServletResponse response) {
        if (profileForm.getNewPassword() != null && !profileForm.getNewPassword().isBlank()) {
            if (profileForm.getNewPassword().length() < 8) {
                bindingResult.rejectValue("newPassword", "size",
                        "Your new password must be at least 8 characters.");
            } else if (profileForm.getNewPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
                bindingResult.rejectValue("newPassword", "size",
                        "Your new password must use 72 UTF-8 bytes or fewer.");
            }
        }
        if (bindingResult.hasErrors()) {
            return renderProfileWithErrors(userDetails, model);
        }

        try {
            Account account = accountService.updateProfile(userDetails.getUsername(), profileForm);
            String effectivePassword = profileForm.getNewPassword() == null
                    || profileForm.getNewPassword().isBlank()
                    ? profileForm.getCurrentPassword()
                    : profileForm.getNewPassword();
            Authentication authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(
                            account.getEmail(), effectivePassword));
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);
            request.getSession(true);
            request.changeSessionId();
            securityContextRepository.saveContext(context, request, response);
            redirectAttributes.addAttribute("updated", "true");
            return "redirect:/user/profile";
        } catch (DuplicateEmailException exception) {
            bindingResult.rejectValue("email", "duplicate", "An account with this email already exists.");
            return renderProfileWithErrors(userDetails, model);
        } catch (InvalidCurrentPasswordException exception) {
            bindingResult.rejectValue("currentPassword", "invalid",
                    "Your current password is incorrect.");
            return renderProfileWithErrors(userDetails, model);
        } catch (IllegalArgumentException exception) {
            bindingResult.rejectValue("newPassword", "invalid", exception.getMessage());
            return renderProfileWithErrors(userDetails, model);
        }
    }

    @GetMapping("/admin/dashboard")
    public String adminDashboard(
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {
        adminDashboardService.populate(model);
        model.addAttribute("currentAccount", accountService.findByEmail(userDetails.getUsername()));
        if (!model.containsAttribute("staffAccountForm")) {
            model.addAttribute("staffAccountForm", new AccountRegistrationForm());
        }
        return "admin-dashboard";
    }

    private String renderProfileWithErrors(UserDetails userDetails, Model model) {
        Account account = accountService.findByEmail(userDetails.getUsername());
        model.addAttribute("currentAccount", account);
        model.addAttribute("account", account);
        model.addAttribute("currentPage", "profile");
        model.addAttribute("updated", false);
        return "user-dashboard";
    }
}
