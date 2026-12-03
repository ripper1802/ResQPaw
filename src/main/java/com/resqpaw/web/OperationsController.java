package com.resqpaw.web;

import com.resqpaw.account.AccountService;
import com.resqpaw.account.AccountRole;
import com.resqpaw.account.AccountRegistrationForm;
import com.resqpaw.account.AccountNameForm;
import com.resqpaw.account.AccountProfileForm;
import com.resqpaw.account.AccountProfileForm;
import com.resqpaw.operations.AdoptionStatus;
import com.resqpaw.operations.AdoptionStage;
import com.resqpaw.operations.AdoptionType;
import com.resqpaw.operations.AnimalCompatibility;
import com.resqpaw.operations.ForumCategory;
import com.resqpaw.operations.ForumPost;
import com.resqpaw.operations.IncidentType;
import com.resqpaw.operations.IncidentUrgency;
import com.resqpaw.operations.IncidentStatus;
import com.resqpaw.operations.LostFoundPet;
import com.resqpaw.operations.LostFoundStatus;
import com.resqpaw.operations.OperationsService;
import com.resqpaw.operations.ShelterAnimal;
import com.resqpaw.operations.ShelterCareType;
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
import java.time.LocalDateTime;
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
            @RequestParam(defaultValue = "false") boolean editProfile,
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {
        var currentAccount = accountService.findByEmail(userDetails.getUsername());
        model.addAttribute("currentAccount", currentAccount);
        model.addAttribute("profileEditMode", editProfile);
        if (!model.containsAttribute("profileForm")) {
            AccountProfileForm profileForm = new AccountProfileForm();
            profileForm.setName(currentAccount.getName());
            profileForm.setEmail(currentAccount.getEmail());
            model.addAttribute("profileForm", profileForm);
        }
        model.addAttribute("deployments", operationsService.responderDeployments(userDetails.getUsername()));
        var queue = operationsService.responderQueue();
        model.addAttribute("queuePosition", queue.stream()
                .filter(entry -> entry.getResponderEmail().equals(userDetails.getUsername()))
                .mapToLong(entry -> entry.getQueuePosition())
                .findFirst()
                .orElse(0));
        return "responder-dashboard";
    }

    @GetMapping("/user/reports/{id}/photo")
    public ResponseEntity<byte[]> citizenReportPhoto(
            @PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        com.resqpaw.operations.IncidentReport report =
                operationsService.findCitizenIncident(id, userDetails.getUsername());
        return mediaResponse(report.getPhotoData(), report.getPhotoContentType());
    }

    @GetMapping("/user/lost-found/{id}/photo")
    public ResponseEntity<byte[]> citizenLostFoundPhoto(@PathVariable Long id) {
        LostFoundPet pet = operationsService.findLostFoundPet(id);
        return mediaResponse(pet.getPhotoData(), pet.getPhotoContentType());
    }

    @GetMapping("/responder/reports/{id}/photo")
    public ResponseEntity<byte[]> responderReportPhoto(
            @PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        return reportPhoto(operationsService.responderIncidentPhoto(id, userDetails.getUsername()));
    }

    @GetMapping("/partner/reports/{id}/photo")
    public ResponseEntity<byte[]> partnerReportPhoto(@PathVariable Long id) {
        return reportPhoto(operationsService.findIncident(id));
    }

    @PostMapping("/responder/reports/{id}/status")
    public String updateIncidentStatus(
            @PathVariable Long id,
            @RequestParam IncidentStatus status,
            @RequestParam(required = false) String missionReport,
            @RequestParam(required = false) String triageNotes,
            @RequestParam(name = "conditionPhoto", required = false) List<MultipartFile> conditionPhotos,
            @RequestParam(required = false) String rescuedAnimalSpecies,
            @RequestParam(required = false) String rescuedAnimalEstimatedAge,
            @RequestParam(required = false) String rescuedAnimalSex,
            @RequestParam(required = false) String rescuedAnimalMarkings,
            @RequestParam(required = false) String rescuedAnimalCondition,
            @RequestParam(required = false) String handoverRecipient,
            @RequestParam(required = false) String handoverNotes,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.updateIncidentStatus(
                    id, userDetails.getUsername(), status, missionReport, triageNotes, conditionPhotos,
                    rescuedAnimalSpecies, rescuedAnimalEstimatedAge, rescuedAnimalSex,
                    rescuedAnimalMarkings, rescuedAnimalCondition,
                    handoverRecipient, handoverNotes);
            redirectAttributes.addFlashAttribute("successMessage", "Mission status updated.");
        } catch (IllegalArgumentException | IOException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/responder/dashboard";
    }

    @PostMapping("/responder/deployments/{id}/accept")
    public String acceptDeployment(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.acceptDeployment(id, userDetails.getUsername());
            redirectAttributes.addFlashAttribute("successMessage", "Deployment accepted. The incident is assigned to you.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/responder/dashboard";
    }

    @PostMapping("/responder/deployments/{id}/decline")
    public String declineDeployment(
            @PathVariable Long id,
            @RequestParam(required = false) String note,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.declineDeployment(id, userDetails.getUsername(), note);
            redirectAttributes.addFlashAttribute("successMessage", "Deployment declined. You have moved to the end of the responder queue.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/responder/dashboard";
    }

    @GetMapping("/responder/deployments/{id}/condition-photo")
    public ResponseEntity<byte[]> responderConditionPhoto(
            @PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        var deployment = operationsService.responderConditionPhoto(id, userDetails.getUsername());
        return mediaResponse(deployment.getConditionPhotoData(), deployment.getConditionPhotoContentType());
    }

    @GetMapping("/responder/deployments/{id}/condition-photos/{photoId}")
    public ResponseEntity<byte[]> responderAdditionalConditionPhoto(
            @PathVariable Long id,
            @PathVariable Long photoId,
            @AuthenticationPrincipal UserDetails userDetails) {
        var photo = operationsService.responderConditionPhoto(id, photoId, userDetails.getUsername());
        return mediaResponse(photo.getPhotoData(), photo.getContentType());
    }

    @GetMapping("/shelter/dashboard")
    public String shelterDashboard(
            @RequestParam(defaultValue = "false") boolean editProfile,
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {
        var currentAccount = accountService.findByEmail(userDetails.getUsername());
        List<ShelterAnimal> animals = operationsService.shelterAnimalsForShelter(currentAccount.getId());
        model.addAttribute("currentAccount", currentAccount);
        model.addAttribute("profileEditMode", editProfile);
        if (!model.containsAttribute("profileForm")) {
            AccountProfileForm profileForm = new AccountProfileForm();
            profileForm.setName(currentAccount.getName());
            profileForm.setEmail(currentAccount.getEmail());
            model.addAttribute("profileForm", profileForm);
        }
        model.addAttribute("animals", animals);
        model.addAttribute("unassignedAnimals", operationsService.unassignedShelterAnimals());
        model.addAttribute("careLogsByAnimal", operationsService.shelterCareLogs(
                animals.stream().map(ShelterAnimal::getId).toList()));
        model.addAttribute("applications", operationsService.shelterApplications(currentAccount.getId()));
        model.addAttribute("occupancy", operationsService.shelterOccupancy(currentAccount.getId()));
        model.addAttribute("capacity", operationsService.shelterCapacity(currentAccount.getId()));
        model.addAttribute("availableCount", animals.stream()
                .filter(ShelterAnimal::isAvailable)
                .filter(animal -> !animal.isInQuarantine() && !animal.isOnLegalHold())
                .count());
        model.addAttribute("quarantineCount", animals.stream().filter(ShelterAnimal::isInQuarantine).count());
        model.addAttribute("legalHoldCount", animals.stream().filter(ShelterAnimal::isOnLegalHold).count());
        model.addAttribute("adoptedCount", animals.stream()
                .filter(animal -> animal.getStatus() == ShelterStatus.ADOPTED).count());
        model.addAttribute("fosteredCount", animals.stream()
                .filter(animal -> animal.getStatus() == ShelterStatus.FOSTERED).count());
        model.addAttribute("reclaimedCount", animals.stream()
                .filter(animal -> animal.getStatus() == ShelterStatus.RECLAIMED).count());
        model.addAttribute("transferredCount", animals.stream()
                .filter(animal -> animal.getStatus() == ShelterStatus.TRANSFERRED).count());
        model.addAttribute("releasedCount", animals.stream()
                .filter(animal -> animal.getStatus() == ShelterStatus.RELEASED).count());
        model.addAttribute("averageLengthOfStay", Math.round(animals.stream()
                .filter(animal -> animal.getStatus() == ShelterStatus.IN_CARE)
                .mapToLong(ShelterAnimal::getLengthOfStayDays)
                .average()
                .orElse(0)));
        model.addAttribute("shelterCareTypes", ShelterCareType.values());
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
            @RequestParam(required = false) String breed,
            @RequestParam(required = false) String ageGroup,
            @RequestParam(required = false) String size,
            @RequestParam(required = false) String microchipId,
            @RequestParam(required = false) String intakeNotes,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate legalHoldUntil,
            @RequestParam(required = false) String currentLocation,
            @RequestParam(required = false) String assignedCaregiver,
            @RequestParam(required = false) MultipartFile intakePhoto,
            @RequestParam(defaultValue = "false") boolean available,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) throws IOException {
        try {
            operationsService.intakeAnimal(
                    name, species, source, intakeDate, quarantineUntil, vaccinationHistory,
                    compatibilityTags, available, breed, ageGroup, size,
                    accountService.findByEmail(userDetails.getUsername()).getId(),
                    microchipId, intakeNotes, legalHoldUntil, currentLocation, assignedCaregiver, intakePhoto);
            redirectAttributes.addFlashAttribute("successMessage", "Animal intake recorded.");
        } catch (IllegalArgumentException | IOException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/shelter/dashboard";
    }

    @GetMapping("/shelter/animals/{id}/photo")
    public ResponseEntity<byte[]> shelterAnimalPhoto(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        var animal = operationsService.shelterAnimalPhoto(
                id, accountService.findByEmail(userDetails.getUsername()).getId());
        return mediaResponse(animal.getIntakePhotoData(), animal.getIntakePhotoContentType());
    }

    @PostMapping("/shelter/animals/{id}/care")
    public String recordShelterCare(
            @PathVariable Long id,
            @RequestParam ShelterCareType type,
            @RequestParam String notes,
            @RequestParam(required = false) String currentLocation,
            @RequestParam(required = false) String assignedCaregiver,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.addShelterCareLog(
                    id, accountService.findByEmail(userDetails.getUsername()).getId(),
                    userDetails.getUsername(), type, notes, currentLocation, assignedCaregiver);
            redirectAttributes.addFlashAttribute("successMessage", "Care activity recorded.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/shelter/dashboard";
    }

    @PostMapping("/shelter/capacity")
    public String updateShelterCapacity(
            @RequestParam int capacity,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.updateShelterCapacity(
                    accountService.findByEmail(userDetails.getUsername()).getId(), capacity);
            redirectAttributes.addFlashAttribute("successMessage", "Shelter capacity updated.");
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
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate legalHoldUntil,
            @RequestParam(defaultValue = "") String vaccinationHistory,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.updateMedicalRecord(
                    id, accountService.findByEmail(userDetails.getUsername()).getId(),
                    userDetails.getUsername(), quarantineUntil, legalHoldUntil, vaccinationHistory);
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
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.updateAnimalAvailability(
                    id, accountService.findByEmail(userDetails.getUsername()).getId(), available);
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
            @RequestParam(required = false) String outcomeNote,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.updateShelterStatus(
                    id, accountService.findByEmail(userDetails.getUsername()).getId(),
                    userDetails.getUsername(), status, outcomeNote);
            redirectAttributes.addFlashAttribute("successMessage", "Shelter placement status updated.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/shelter/dashboard";
    }

    @PostMapping("/shelter/applications/{id}/status")
    public String updateAdoptionStatus(
            @PathVariable Long id,
            @RequestParam(required = false) AdoptionStage stage,
            @RequestParam(required = false) AdoptionStatus status,
            @RequestParam(required = false) String placementAgreementReference,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime meetGreetAt,
            @RequestParam(required = false) String meetGreetFormat,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        try {
            Long shelterAccountId = accountService.findByEmail(userDetails.getUsername()).getId();
            if (stage != null) {
                operationsService.updateAdoptionStatus(
                        id, shelterAccountId, stage, meetGreetAt, meetGreetFormat,
                        placementAgreementReference, userDetails.getUsername());
            } else if (status != null) {
                operationsService.updateAdoptionStatus(
                        id, shelterAccountId, userDetails.getUsername(), status, placementAgreementReference);
            } else {
                throw new IllegalArgumentException("Choose an application status.");
            }
            redirectAttributes.addFlashAttribute("successMessage", "Application decision recorded.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/shelter/dashboard";
    }

    @GetMapping("/partner/{page:dashboard|responders|programs|foster-care|volunteers|aid|incidents|shelter|deployments}")
    public String partnerDashboard(
            @PathVariable String page,
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "false") boolean editProfile,
            Model model) {
        model.addAttribute("currentPage", page);
        var currentAccount = accountService.findByEmail(userDetails.getUsername());
        model.addAttribute("currentAccount", currentAccount);
        boolean profileEditMode = editProfile && "dashboard".equals(page);
        model.addAttribute("profileEditMode", profileEditMode);
        if (profileEditMode) {
            AccountNameForm form = new AccountNameForm();
            form.setName(currentAccount.getName());
            model.addAttribute("accountNameForm", form);
        }
        model.addAttribute("shelters", operationsService.shelterCapacitySummaries());
        model.addAttribute("unassignedShelterOccupancy", operationsService.unassignedShelterOccupancy());
        model.addAttribute("programs", operationsService.allPartnerPrograms());
        model.addAttribute("incidents", operationsService.allIncidents());
        model.addAttribute("responderQueue", operationsService.responderQueue());
        model.addAttribute("activeResponderEmails", operationsService.activeResponderEmails());
        model.addAttribute("nextResponder", operationsService.nextAvailableResponder());
        var deployments = operationsService.allIncidentDeployments();
        model.addAttribute("deployments", deployments);
        model.addAttribute("activeIncidentIds", deployments.stream()
                .filter(deployment -> deployment.getStatus() == com.resqpaw.operations.IncidentDeploymentStatus.AWAITING_RESPONSE
                        || deployment.getStatus() == com.resqpaw.operations.IncidentDeploymentStatus.ACCEPTED)
                .map(deployment -> deployment.getIncident().getId())
                .distinct()
                .toList());
        model.addAttribute("animals", operationsService.allShelterAnimals());
        var caregivers = operationsService.allFosterCaregivers();
        model.addAttribute("fosterCaregivers", caregivers);
        model.addAttribute("fosterActiveCounts", caregivers.stream().collect(
                java.util.stream.Collectors.toMap(
                        com.resqpaw.operations.FosterCaregiver::getId,
                        caregiver -> operationsService.activeFosterCount(caregiver.getId()))));
        model.addAttribute("fosterAssignments", operationsService.allFosterAssignments());
        model.addAttribute("fosterEligibleAnimals", operationsService.fosterEligibleAnimals());
        model.addAttribute("volunteers", operationsService.allPartnerVolunteers());
        model.addAttribute("aidListings", operationsService.allSharedAidListings());
        return "partner-dashboard";
    }

    @PostMapping("/partner/incidents/{id}/deploy")
    public String deployIncident(
            @PathVariable Long id,
            @RequestParam(required = false) Long shelterId,
            @RequestParam(required = false) String shelterDestination,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        try {
            var deployment = shelterId == null
                    ? operationsService.deployIncident(id, userDetails.getUsername(), shelterDestination)
                    : operationsService.deployIncident(id, userDetails.getUsername(), shelterId);
            redirectAttributes.addFlashAttribute(
                    "successMessage", "Deployment sent to " + deployment.getResponderName() + ".");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/partner/incidents";
    }

    @PostMapping("/partner/deployments/{id}/destination")
    public String assignDeploymentDestination(
            @PathVariable Long id,
            @RequestParam(required = false) Long shelterId,
            @RequestParam(required = false) String shelterDestination,
            RedirectAttributes redirectAttributes) {
        try {
            if (shelterId == null) {
                operationsService.assignDeploymentDestination(id, shelterDestination);
            } else {
                operationsService.assignDeploymentDestination(id, shelterId);
            }
            redirectAttributes.addFlashAttribute("successMessage", "Rescue destination saved for this deployment.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/partner/deployments";
    }

    @PostMapping("/partner/programs")
    public String createPartnerProgram(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam String type,
            @RequestParam String title,
            @RequestParam String details,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate scheduledFor,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.createPartnerProgram(userDetails.getUsername(), type, title, details, scheduledFor);
            redirectAttributes.addFlashAttribute("successMessage", "Coordination program created.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/partner/programs";
    }

    @PostMapping("/partner/foster-caregivers")
    public String registerFosterCaregiver(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam String name,
            @RequestParam String contactEmail,
            @RequestParam String location,
            @RequestParam int capacity,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.registerFosterCaregiver(
                    userDetails.getUsername(), name, contactEmail, location, capacity);
            redirectAttributes.addFlashAttribute(
                    "successMessage", "Foster caregiver added. Verify the home before assigning an animal.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/partner/foster-care";
    }

    @PostMapping("/partner/foster-caregivers/{id}/verification")
    public String updateFosterCaregiverVerification(
            @PathVariable Long id,
            @RequestParam boolean verified,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.updateFosterCaregiverVerification(id, verified);
            redirectAttributes.addFlashAttribute("successMessage", "Foster caregiver verification updated.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/partner/foster-care";
    }

    @PostMapping("/partner/foster-assignments")
    public String assignFosterAnimal(
            @RequestParam Long caregiverId,
            @RequestParam Long animalId,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.assignAnimalToFoster(caregiverId, animalId);
            redirectAttributes.addFlashAttribute("successMessage", "Cleared animal assigned to foster care.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/partner/foster-care";
    }

    @PostMapping("/partner/foster-assignments/{id}/complete")
    public String completeFosterAssignment(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.completeFosterAssignment(id);
            redirectAttributes.addFlashAttribute("successMessage", "Foster placement completed.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/partner/foster-care";
    }

    @PostMapping("/partner/volunteers")
    public String onboardVolunteer(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam(required = false) String phone,
            @RequestParam String interests,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.onboardVolunteer(userDetails.getUsername(), name, email, phone, interests);
            redirectAttributes.addFlashAttribute("successMessage", "Volunteer added to the onboarding list.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/partner/volunteers";
    }

    @PostMapping("/partner/volunteers/{id}/status")
    public String updatePartnerVolunteerStatus(
            @PathVariable Long id,
            @RequestParam String status,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.updatePartnerVolunteerStatus(id, status);
            redirectAttributes.addFlashAttribute("successMessage", "Volunteer status updated.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/partner/volunteers";
    }

    @PostMapping("/partner/aid")
    public String createSharedAidListing(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam String direction,
            @RequestParam String category,
            @RequestParam String item,
            @RequestParam String quantity,
            @RequestParam String location,
            @RequestParam String details,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.createSharedAidListing(
                    userDetails.getUsername(), direction, category, item, quantity, location, details);
            redirectAttributes.addFlashAttribute("successMessage", "Shared resource listing posted.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/partner/aid";
    }

    @PostMapping("/partner/aid/{id}/status")
    public String updateSharedAidStatus(
            @PathVariable Long id,
            @RequestParam String status,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.updateSharedAidStatus(id, status);
            redirectAttributes.addFlashAttribute("successMessage", "Shared aid listing updated.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/partner/aid";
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
        return "redirect:/partner/programs";
    }

    @PostMapping("/user/reports")
    public String submitIncident(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam String description,
            @RequestParam double latitude,
            @RequestParam double longitude,
            @RequestParam(required = false) MultipartFile photo,
            @RequestParam(defaultValue = "STRAY_SIGHTING") IncidentType incidentType,
            @RequestParam(defaultValue = "MEDIUM") IncidentUrgency urgency,
            @RequestParam(required = false) String reportedSpecies,
            RedirectAttributes redirectAttributes) throws IOException {
        try {
            var report = operationsService.submitIncident(
                    userDetails.getUsername(), description, latitude, longitude, photo,
                    incidentType, urgency, reportedSpecies);
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Your incident report was submitted. Reference number: " + report.getReferenceNumber() + ".");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/user/incidents";
    }

    @PostMapping("/user/lost-found")
    public String submitLostFoundPet(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam LostFoundStatus status,
            @RequestParam String publicContactEmail,
            @RequestParam String name,
            @RequestParam String species,
            @RequestParam(required = false) String breed,
            @RequestParam String description,
            @RequestParam String lastSeenLocation,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate lastSeenDate,
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude,
            @RequestParam(required = false) MultipartFile photo,
            RedirectAttributes redirectAttributes) throws IOException {
        try {
            operationsService.submitLostFoundPet(
                    userDetails.getUsername(), publicContactEmail, status, name, species, breed, description,
                    lastSeenLocation, lastSeenDate, latitude, longitude, photo);
            redirectAttributes.addFlashAttribute("successMessage", "Your lost/found pet listing was posted.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/user/lost-found";
    }

    @PostMapping("/user/lost-found/{id}/reunited")
    public String markPetReunited(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.markPetReunited(id, userDetails.getUsername());
            redirectAttributes.addFlashAttribute("successMessage", "The listing was marked reunited.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/user/lost-found";
    }

    @PostMapping("/user/forum")
    public String createForumPost(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam ForumCategory category,
            @RequestParam String title,
            @RequestParam String body,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.createForumPost(userDetails.getUsername(), category, title, body);
            redirectAttributes.addFlashAttribute("successMessage", "Your community discussion was posted.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/user/adoption";
    }

    @PostMapping("/user/forum/{id}/replies")
    public String replyToForumPost(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam String body,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.replyToForumPost(id, userDetails.getUsername(), body);
            redirectAttributes.addFlashAttribute("successMessage", "Your reply was posted.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/user/adoption";
    }

    @PostMapping("/user/adoptions")
    public String submitAdoption(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam Long animalId,
            @RequestParam AdoptionType type,
            @RequestParam String compatibilityNotes,
            @RequestParam(defaultValue = "Not provided") String householdDetails,
            @RequestParam(defaultValue = "Not provided") String petExperience,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime meetGreetAt,
            @RequestParam(required = false) String meetGreetFormat,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.submitAdoption(
                    userDetails.getUsername(), animalId, type, compatibilityNotes,
                    householdDetails, petExperience, meetGreetAt, meetGreetFormat);
            redirectAttributes.addFlashAttribute(
                    "successMessage", "Your application and screening details were sent to the shelter.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/user/adoption";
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

    @PostMapping("/admin/accounts/{id}/archive")
    public String archiveAccount(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails admin,
            RedirectAttributes redirectAttributes) {
        try {
            accountService.archiveAccount(id, admin.getUsername());
            redirectAttributes.addFlashAttribute("successMessage", "Account archived. The user can no longer sign in.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/admin/accounts/{id}/restore")
    public String restoreAccount(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            accountService.restoreAccount(id);
            redirectAttributes.addFlashAttribute("successMessage", "Account restored.");
        } catch (IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/admin/accounts/{id}/delete")
    public String deleteAccount(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails admin,
            RedirectAttributes redirectAttributes) {
        try {
            accountService.deleteAccount(id, admin.getUsername());
            redirectAttributes.addFlashAttribute("successMessage", "Account permanently deleted.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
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
            populateAdminDashboard(model, admin);
            model.addAttribute("staffAccountForm", form);
            model.addAttribute("staffAccountRole", role);
            model.addAttribute("staffAccountFormErrors", true);
            return "admin-dashboard";
        }
        try {
            accountService.createAccount(form, role, admin.getUsername());
            redirectAttributes.addFlashAttribute("successMessage", "Staff account created and role assignment logged.");
            return "redirect:/admin/dashboard";
        } catch (com.resqpaw.account.DuplicateEmailException exception) {
            bindingResult.rejectValue("email", "duplicate", "An account with this email already exists.");
            populateAdminDashboard(model, admin);
            model.addAttribute("staffAccountForm", form);
            model.addAttribute("staffAccountRole", role);
            model.addAttribute("staffAccountFormErrors", true);
            return "admin-dashboard";
        } catch (IllegalArgumentException exception) {
            bindingResult.reject("role", exception.getMessage());
            populateAdminDashboard(model, admin);
            model.addAttribute("staffAccountForm", form);
            model.addAttribute("staffAccountRole", role);
            model.addAttribute("staffAccountFormErrors", true);
            return "admin-dashboard";
        }
    }

    private void populateAdminDashboard(Model model, UserDetails admin) {
        adminDashboardService.populate(model);
        model.addAttribute("currentAccount", accountService.findByEmail(admin.getUsername()));
        model.addAttribute("profileEditMode", false);
    }

    private ResponseEntity<byte[]> reportPhoto(com.resqpaw.operations.IncidentReport report) {
        return mediaResponse(report.getPhotoData(), report.getPhotoContentType());
    }

    private ResponseEntity<byte[]> mediaResponse(byte[] data, String mediaType) {
        if (data == null || mediaType == null) {
            return ResponseEntity.notFound().build();
        }
        MediaType contentType = MediaType.parseMediaType(mediaType);
        return ResponseEntity.ok()
                .header("X-Content-Type-Options", "nosniff")
                .contentType(contentType)
                .body(data);
    }
}
