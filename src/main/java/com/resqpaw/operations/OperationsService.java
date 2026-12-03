package com.resqpaw.operations;

import com.resqpaw.account.Account;
import com.resqpaw.account.AccountRepository;
import com.resqpaw.account.AccountRole;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class OperationsService {

    private static final int MAX_PHOTO_BYTES = 5 * 1024 * 1024;
    private static final int MAX_CONDITION_PHOTOS = 5;
    private static final long MAX_CONDITION_PHOTO_BYTES = 25L * 1024 * 1024;
    private static final List<String> ALLOWED_IMAGE_TYPES =
            List.of("image/jpeg", "image/png", "image/webp", "image/gif");
    private static final List<String> ALLOWED_INCIDENT_MEDIA_TYPES = List.of(
            "image/jpeg", "image/png", "image/webp", "image/gif",
            "video/mp4", "video/webm", "video/quicktime");
    private static final List<IncidentStatus> RESPONDER_FLOW = List.of(
            IncidentStatus.PENDING,
            IncidentStatus.DISPATCHED,
            IncidentStatus.EN_ROUTE,
            IncidentStatus.ANIMAL_SECURED,
            IncidentStatus.TRANSPORTING_TO_SHELTER,
            IncidentStatus.RESOLVED);
    private static final List<IncidentDeploymentStatus> ACTIVE_DEPLOYMENT_STATUSES = List.of(
            IncidentDeploymentStatus.AWAITING_RESPONSE, IncidentDeploymentStatus.ACCEPTED);
    private static final List<String> PARTNER_STATUSES = List.of("PLANNED", "COORDINATING", "COMPLETE");
    private static final List<String> PARTNER_PROGRAM_TYPES =
            List.of("RESCUE", "SPAY_NEUTER", "ADOPTION_DRIVE", "OUTREACH", "ANNOUNCEMENT");
    private static final List<String> VOLUNTEER_STATUSES = List.of("PENDING", "ACTIVE", "INACTIVE");
    private static final List<String> AID_DIRECTIONS = List.of("OFFER", "NEED");
    private static final List<String> AID_STATUSES = List.of("OPEN", "RESOLVED");

    private final AccountRepository accountRepository;
    private final IncidentReportRepository incidentRepository;
    private final AdoptionApplicationRepository adoptionRepository;
    private final ShelterAnimalRepository animalRepository;
    private final ShelterCareLogRepository shelterCareLogRepository;
    private final PartnerProgramRepository programRepository;
    private final LostFoundPetRepository lostFoundRepository;
    private final ForumPostRepository forumPostRepository;
    private final FosterCaregiverRepository fosterCaregiverRepository;
    private final FosterAssignmentRepository fosterAssignmentRepository;
    private final PartnerVolunteerRepository partnerVolunteerRepository;
    private final SharedAidListingRepository sharedAidListingRepository;
    private final ResponderQueueRepository responderQueueRepository;
    private final IncidentDeploymentRepository incidentDeploymentRepository;
    private final int shelterCapacity;

    public OperationsService(
            AccountRepository accountRepository,
            IncidentReportRepository incidentRepository,
            AdoptionApplicationRepository adoptionRepository,
            ShelterAnimalRepository animalRepository,
            ShelterCareLogRepository shelterCareLogRepository,
            PartnerProgramRepository programRepository,
            LostFoundPetRepository lostFoundRepository,
            ForumPostRepository forumPostRepository,
            FosterCaregiverRepository fosterCaregiverRepository,
            FosterAssignmentRepository fosterAssignmentRepository,
            PartnerVolunteerRepository partnerVolunteerRepository,
            SharedAidListingRepository sharedAidListingRepository,
            ResponderQueueRepository responderQueueRepository,
            IncidentDeploymentRepository incidentDeploymentRepository,
            @Value("${resqpaw.shelter.capacity:100}") int shelterCapacity) {
        this.accountRepository = accountRepository;
        this.incidentRepository = incidentRepository;
        this.adoptionRepository = adoptionRepository;
        this.animalRepository = animalRepository;
        this.shelterCareLogRepository = shelterCareLogRepository;
        this.programRepository = programRepository;
        this.lostFoundRepository = lostFoundRepository;
        this.forumPostRepository = forumPostRepository;
        this.fosterCaregiverRepository = fosterCaregiverRepository;
        this.fosterAssignmentRepository = fosterAssignmentRepository;
        this.partnerVolunteerRepository = partnerVolunteerRepository;
        this.sharedAidListingRepository = sharedAidListingRepository;
        this.responderQueueRepository = responderQueueRepository;
        this.incidentDeploymentRepository = incidentDeploymentRepository;
        if (shelterCapacity < 0) {
            throw new IllegalArgumentException("Shelter capacity cannot be negative.");
        }
        this.shelterCapacity = shelterCapacity;
    }

    @Transactional
    public IncidentReport submitIncident(String reporterEmail, String description, double latitude, double longitude,
                                        MultipartFile photo) throws IOException {
        return submitIncident(reporterEmail, description, latitude, longitude, photo,
                IncidentType.STRAY_SIGHTING, IncidentUrgency.MEDIUM);
    }

    @Transactional
    public IncidentReport submitIncident(
            String reporterEmail, String description, double latitude, double longitude,
            MultipartFile photo, IncidentType incidentType, IncidentUrgency urgency) throws IOException {
        return submitIncident(
                reporterEmail, description, latitude, longitude, photo, incidentType, urgency, null);
    }

    @Transactional
    public IncidentReport submitIncident(
            String reporterEmail, String description, double latitude, double longitude,
            MultipartFile photo, IncidentType incidentType, IncidentUrgency urgency,
            String reportedSpecies) throws IOException {
        if (description == null || description.isBlank() || description.length() > 2000) {
            throw new IllegalArgumentException("Describe the incident in 1 to 2,000 characters.");
        }
        String cleanedSpecies = cleanOptional(reportedSpecies);
        if (cleanedSpecies != null && cleanedSpecies.length() > 80) {
            throw new IllegalArgumentException("Animal species must be 80 characters or fewer.");
        }
        if (!Double.isFinite(latitude) || latitude < -90 || latitude > 90
                || !Double.isFinite(longitude) || longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("Enter valid GPS coordinates.");
        }
        byte[] photoData = null;
        String contentType = null;
        if (photo != null && !photo.isEmpty()) {
            contentType = photo.getContentType();
            if (photo.getSize() > MAX_PHOTO_BYTES) {
                throw new IllegalArgumentException("Photos and videos must be 5 MB or smaller.");
            }
            if (contentType == null
                    || !ALLOWED_INCIDENT_MEDIA_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("Upload a JPEG, PNG, WebP, GIF, MP4, WebM, or QuickTime file.");
            }
            photoData = photo.getBytes();
        }
        Account reporter = accountRepository.findByEmail(reporterEmail)
                .orElseThrow(() -> new IllegalStateException("The authenticated account no longer exists."));
        IncidentReport report = incidentRepository.save(new IncidentReport(
                reporter.getEmail(), reporter.getName(), description.trim(), latitude, longitude,
                photoData, contentType, incidentType, urgency, cleanedSpecies));
        report.getStatusHistory().add(new IncidentStatusEvent(report, IncidentStatus.PENDING));
        return incidentRepository.save(report);
    }

    @Transactional(readOnly = true)
    public List<IncidentReport> citizenReports(String email) {
        List<IncidentReport> reports = incidentRepository.findByReporterEmailOrderByCreatedAtDesc(email);
        reports.forEach(report -> report.getStatusHistory().size());
        return reports;
    }

    @Transactional(readOnly = true)
    public List<IncidentReport> allIncidents() {
        return incidentRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public List<ResponderQueueEntry> responderQueue() {
        List<ResponderQueueEntry> queue = responderQueueRepository.findAllByOrderByQueuePositionAsc();
        long position = queue.stream().mapToLong(ResponderQueueEntry::getQueuePosition).max().orElse(0);
        for (Account responder : accountRepository.findByRoleAndArchivedFalseOrderByCreatedAtAsc(
                AccountRole.RESPONDER)) {
            if (responderQueueRepository.findByResponderEmail(responder.getEmail()).isEmpty()) {
                responderQueueRepository.save(
                        new ResponderQueueEntry(responder.getEmail(), responder.getName(), ++position));
            }
        }
        return responderQueueRepository.findAllByOrderByQueuePositionAsc();
    }

    @Transactional(readOnly = true)
    public List<IncidentDeployment> allIncidentDeployments() {
        List<IncidentDeployment> deployments = incidentDeploymentRepository.findAllByOrderByCreatedAtDesc();
        deployments.forEach(this::initializeDeploymentView);
        return deployments;
    }

    @Transactional(readOnly = true)
    public List<IncidentDeployment> responderDeployments(String responderEmail) {
        List<IncidentDeployment> deployments =
                incidentDeploymentRepository.findByResponderEmailOrderByCreatedAtDesc(responderEmail);
        deployments.forEach(deployment -> {
            initializeDeploymentView(deployment);
            deployment.getAdditionalConditionPhotos().size();
        });
        return deployments;
    }

    private void initializeDeploymentView(IncidentDeployment deployment) {
        IncidentReport report = deployment.getIncident();
        report.getDescription();
        report.getStatus();
        report.getReporterName();
        report.getReporterEmail();
        report.getLatitude();
        report.getLongitude();
        report.getPhotoData();
        deployment.getMissionReports().size();
    }

    @Transactional(readOnly = true)
    public List<String> activeResponderEmails() {
        return incidentDeploymentRepository.findAllByStatusIn(ACTIVE_DEPLOYMENT_STATUSES).stream()
                .map(IncidentDeployment::getResponderEmail)
                .distinct()
                .toList();
    }

    @Transactional(readOnly = true)
    public ResponderQueueEntry nextAvailableResponder() {
        Set<String> busyResponders = Set.copyOf(activeResponderEmails());
        return nextAvailableResponder(busyResponders);
    }

    private ResponderQueueEntry nextAvailableResponder(Set<String> busyResponders) {
        return responderQueueRepository.findAllByOrderByQueuePositionAsc().stream()
                .filter(entry -> !busyResponders.contains(entry.getResponderEmail()))
                .filter(entry -> accountRepository.findByEmail(entry.getResponderEmail())
                        .filter(account -> !account.isArchived() && account.getRole() == AccountRole.RESPONDER)
                        .isPresent())
                .findFirst()
                .orElse(null);
    }

    @Transactional
    public IncidentDeployment deployIncident(Long incidentId, String partnerEmail, String shelterDestination) {
        if (isBlankOrTooLong(shelterDestination, 160)) {
            throw new IllegalArgumentException("Choose a destination shelter or clinic (up to 160 characters).");
        }
        return createIncidentDeployment(incidentId, partnerEmail, shelterDestination.trim(), null);
    }

    @Transactional
    public IncidentDeployment deployIncident(Long incidentId, String partnerEmail, Long shelterAccountId) {
        Account shelter = activeShelterAccount(shelterAccountId);
        if (shelterOccupancy(shelterAccountId) >= capacityForShelter(shelter)) {
            throw new IllegalArgumentException("The selected shelter has no available capacity.");
        }
        return createIncidentDeployment(incidentId, partnerEmail, shelter.getName(), shelter.getId());
    }

    private IncidentDeployment createIncidentDeployment(
            Long incidentId, String partnerEmail, String shelterDestination, Long shelterAccountId) {
        responderQueue();
        IncidentReport report = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new IllegalArgumentException("Incident report not found."));
        if (report.getStatus() != IncidentStatus.PENDING) {
            throw new IllegalArgumentException("Only pending incident reports can be deployed.");
        }
        if (incidentDeploymentRepository.findFirstByIncident_IdAndStatusInOrderByCreatedAtDesc(
                incidentId, ACTIVE_DEPLOYMENT_STATUSES).isPresent()) {
            throw new IllegalArgumentException("This incident already has an active deployment.");
        }
        ResponderQueueEntry responder = nextAvailableResponder(Set.copyOf(activeResponderEmails()));
        if (responder == null) {
            throw new IllegalArgumentException("There are no available responders assigned to this incident area.");
        }
        return incidentDeploymentRepository.save(new IncidentDeployment(
                report, responder.getResponderEmail(), responder.getResponderName(), partnerEmail,
                shelterDestination, shelterAccountId));
    }

    @Transactional
    public void assignDeploymentDestination(Long deploymentId, String shelterDestination) {
        if (isBlankOrTooLong(shelterDestination, 160)) {
            throw new IllegalArgumentException("Enter a shelter or clinic destination in 1 to 160 characters.");
        }
        IncidentDeployment deployment = incidentDeploymentRepository.findById(deploymentId)
                .orElseThrow(() -> new IllegalArgumentException("Deployment not found."));
        if (deployment.getStatus() == IncidentDeploymentStatus.COMPLETED
                || deployment.getStatus() == IncidentDeploymentStatus.DECLINED
                || deployment.getIncident().getStatus() == IncidentStatus.RESOLVED) {
            throw new IllegalArgumentException("The destination can only be updated on an active deployment.");
        }
        deployment.assignShelterDestination(shelterDestination.trim());
    }

    @Transactional
    public void assignDeploymentDestination(Long deploymentId, Long shelterAccountId) {
        Account shelter = activeShelterAccount(shelterAccountId);
        if (shelterOccupancy(shelterAccountId) >= capacityForShelter(shelter)) {
            throw new IllegalArgumentException("The selected shelter has no available capacity.");
        }
        IncidentDeployment deployment = incidentDeploymentRepository.findById(deploymentId)
                .orElseThrow(() -> new IllegalArgumentException("Deployment not found."));
        if (deployment.getStatus() == IncidentDeploymentStatus.COMPLETED
                || deployment.getStatus() == IncidentDeploymentStatus.DECLINED
                || deployment.getIncident().getStatus() == IncidentStatus.RESOLVED) {
            throw new IllegalArgumentException("The destination can only be updated on an active deployment.");
        }
        deployment.assignShelterDestination(shelter.getName(), shelter.getId());
    }

    @Transactional
    public void acceptDeployment(Long deploymentId, String responderEmail) {
        IncidentDeployment deployment = ownedDeployment(deploymentId, responderEmail);
        if (deployment.getStatus() != IncidentDeploymentStatus.AWAITING_RESPONSE) {
            throw new IllegalArgumentException("This deployment is no longer awaiting a response.");
        }
        IncidentReport report = deployment.getIncident();
        if (report.getStatus() != IncidentStatus.PENDING
                || incidentDeploymentRepository.findFirstByIncident_IdAndStatusInOrderByCreatedAtDesc(
                        report.getId(), List.of(IncidentDeploymentStatus.ACCEPTED)).isPresent()) {
            throw new IllegalArgumentException("This incident is no longer available for acceptance.");
        }
        deployment.accept();
        report.updateStatus(IncidentStatus.DISPATCHED);
        report.getStatusHistory().add(new IncidentStatusEvent(report, IncidentStatus.DISPATCHED));
    }

    @Transactional
    public void declineDeployment(Long deploymentId, String responderEmail, String note) {
        IncidentDeployment deployment = ownedDeployment(deploymentId, responderEmail);
        if (deployment.getStatus() != IncidentDeploymentStatus.AWAITING_RESPONSE) {
            throw new IllegalArgumentException("This deployment is no longer awaiting a response.");
        }
        if (note != null && note.length() > 500) {
            throw new IllegalArgumentException("The decline note must be 500 characters or fewer.");
        }
        String declineNote = cleanOptional(note);
        if (declineNote == null) {
            throw new IllegalArgumentException("Please provide a reason for declining this deployment.");
        }
        deployment.decline(declineNote);
        rotateResponder(deployment.getResponderEmail());
    }

    @Transactional
    public IncidentDeployment responderConditionPhoto(Long deploymentId, String responderEmail) {
        IncidentDeployment deployment = ownedDeployment(deploymentId, responderEmail);
        if (deployment.getConditionPhotoData() == null) {
            throw new IllegalArgumentException("No rescue condition photo is available.");
        }
        return deployment;
    }

    @Transactional(readOnly = true)
    public IncidentDeploymentPhoto responderConditionPhoto(
            Long deploymentId, Long photoId, String responderEmail) {
        IncidentDeployment deployment = ownedDeployment(deploymentId, responderEmail);
        return deployment.getAdditionalConditionPhotos().stream()
                .filter(photo -> photo.getId().equals(photoId))
                .findFirst()
                .orElseThrow(() -> new org.springframework.security.access.AccessDeniedException(
                        "This photo is not part of your deployment."));
    }

    @Transactional(readOnly = true)
    public IncidentReport responderIncidentPhoto(Long incidentId, String responderEmail) {
        IncidentReport report = findIncident(incidentId);
        incidentDeploymentRepository.findByIncident_IdOrderByCreatedAtDesc(incidentId).stream()
                .filter(deployment -> deployment.getResponderEmail().equals(responderEmail))
                .findFirst()
                .orElseThrow(() -> new org.springframework.security.access.AccessDeniedException(
                        "This incident has not been assigned to you."));
        return report;
    }

    @Transactional
    public void updateIncidentStatus(
            Long id, String responderEmail, IncidentStatus status, String missionReport, String triageNotes,
            List<MultipartFile> conditionPhotos, String rescuedAnimalSpecies, String rescuedAnimalEstimatedAge,
            String rescuedAnimalSex, String rescuedAnimalMarkings, String rescuedAnimalCondition,
            String handoverRecipient, String handoverNotes) throws IOException {
        IncidentReport report = incidentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Incident report not found."));
        IncidentDeployment deployment = incidentDeploymentRepository
                .findFirstByIncident_IdAndStatusInOrderByCreatedAtDesc(
                        id, List.of(IncidentDeploymentStatus.ACCEPTED))
                .filter(assignment -> assignment.getResponderEmail().equals(responderEmail))
                .orElseThrow(() -> new org.springframework.security.access.AccessDeniedException(
                        "This incident is not assigned to you."));
        int currentIndex = RESPONDER_FLOW.indexOf(report.getStatus());
        int nextIndex = RESPONDER_FLOW.indexOf(status);
        if (nextIndex != currentIndex + 1) {
            throw new IllegalArgumentException("Mission status must advance one step at a time.");
        }
        if (missionReport == null || missionReport.isBlank() || missionReport.length() > 2000) {
            throw new IllegalArgumentException("Describe what happened during this step in 1 to 2,000 characters.");
        }

        List<ValidatedConditionPhoto> validatedPhotos = validateConditionPhotos(conditionPhotos);
        if (status == IncidentStatus.ANIMAL_SECURED) {
            if (triageNotes == null || triageNotes.isBlank() || triageNotes.length() > 2000) {
                throw new IllegalArgumentException("Record field triage findings in 1 to 2,000 characters.");
            }
            if (isBlankOrTooLong(rescuedAnimalSpecies, 80)
                    || isBlankOrTooLong(rescuedAnimalEstimatedAge, 60)
                    || isBlankOrTooLong(rescuedAnimalCondition, 500)
                    || exceedsLength(rescuedAnimalSex, 30)
                    || exceedsLength(rescuedAnimalMarkings, 250)) {
                throw new IllegalArgumentException(
                        "Record the rescued animal's species, estimated age, and condition; sex and markings must fit their field limits.");
            }
            ValidatedConditionPhoto firstPhoto = validatedPhotos.isEmpty() ? null : validatedPhotos.get(0);
            deployment.recordTriage(
                    triageNotes.trim(),
                    firstPhoto == null ? null : firstPhoto.data(),
                    firstPhoto == null ? null : firstPhoto.contentType());
            for (int index = 1; index < validatedPhotos.size(); index++) {
                ValidatedConditionPhoto photo = validatedPhotos.get(index);
                deployment.addAdditionalConditionPhoto(photo.data(), photo.contentType());
            }
            deployment.recordRescuedAnimal(
                    rescuedAnimalSpecies.trim(), rescuedAnimalEstimatedAge.trim(),
                    cleanOptional(rescuedAnimalSex), cleanOptional(rescuedAnimalMarkings),
                    rescuedAnimalCondition.trim());
        }
        if (status == IncidentStatus.RESOLVED) {
            if (isBlankOrTooLong(deployment.getShelterDestination(), 160)
                    || isBlankOrTooLong(handoverRecipient, 100)
                    || isBlankOrTooLong(handoverNotes, 1000)) {
                throw new IllegalArgumentException(
                            "A partner must assign a shelter or clinic destination before handover. If this deployment predates destination selection, ask the partner to save its destination on the deployment history. Record the receiving contact and handover notes as well.");
            }
            deployment.completeHandover(handoverRecipient.trim(), handoverNotes.trim());
            rotateResponder(deployment.getResponderEmail());
        }
        deployment.addMissionReport(status, missionReport.trim());
        report.updateStatus(status);
        report.getStatusHistory().add(new IncidentStatusEvent(report, status));
    }

    private List<ValidatedConditionPhoto> validateConditionPhotos(List<MultipartFile> conditionPhotos)
            throws IOException {
        if (conditionPhotos == null) {
            return List.of();
        }
        List<MultipartFile> uploads = conditionPhotos.stream()
                .filter(photo -> photo != null && !photo.isEmpty())
                .toList();
        if (uploads.size() > MAX_CONDITION_PHOTOS) {
            throw new IllegalArgumentException("Upload no more than 5 rescue condition photos.");
        }
        List<ValidatedConditionPhoto> validatedPhotos = new ArrayList<>();
        long totalBytes = 0;
        for (MultipartFile photo : uploads) {
            if (photo.getSize() > MAX_PHOTO_BYTES) {
                throw new IllegalArgumentException("Each rescue condition photo must be 5 MB or smaller.");
            }
            totalBytes += photo.getSize();
            if (totalBytes > MAX_CONDITION_PHOTO_BYTES) {
                throw new IllegalArgumentException("Rescue condition photos must total 25 MB or less.");
            }
            String contentType = photo.getContentType();
            if (contentType == null
                    || !ALLOWED_IMAGE_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("Upload JPEG, PNG, WebP, or GIF rescue condition photos.");
            }
            validatedPhotos.add(new ValidatedConditionPhoto(
                    photo.getBytes(), contentType.toLowerCase(Locale.ROOT)));
        }
        return validatedPhotos;
    }

    private IncidentDeployment ownedDeployment(Long deploymentId, String responderEmail) {
        IncidentDeployment deployment = incidentDeploymentRepository.findById(deploymentId)
                .orElseThrow(() -> new IllegalArgumentException("Deployment not found."));
        if (!deployment.getResponderEmail().equals(responderEmail)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "You cannot access another responder's deployment.");
        }
        return deployment;
    }

    private void rotateResponder(String responderEmail) {
        List<ResponderQueueEntry> queue = responderQueueRepository.findAllByOrderByQueuePositionAsc();
        ResponderQueueEntry completedResponder = queue.stream()
                .filter(entry -> entry.getResponderEmail().equals(responderEmail))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("The assigned responder is missing from the queue."));
        long nextPosition = queue.stream().mapToLong(ResponderQueueEntry::getQueuePosition).max().orElse(0) + 1;
        completedResponder.moveToPosition(nextPosition);
    }

    public IncidentReport findIncident(Long id) {
        return incidentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Incident report not found."));
    }

    public IncidentReport findCitizenIncident(Long id, String reporterEmail) {
        IncidentReport report = findIncident(id);
        if (!report.getReporterEmail().equals(reporterEmail)) {
            throw new AccessDeniedException("You cannot access another resident's incident report.");
        }
        return report;
    }

    public List<NearbyIncident> nearbyIncidents(Double latitude, Double longitude) {
        List<IncidentReport> incidents =
                incidentRepository.findByStatusNotOrderByCreatedAtDesc(IncidentStatus.RESOLVED);
        if (latitude == null || longitude == null) {
            return incidents.stream().map(report -> new NearbyIncident(report, Double.NaN)).toList();
        }
        if (!Double.isFinite(latitude) || latitude < -90 || latitude > 90
                || !Double.isFinite(longitude) || longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("Enter valid GPS coordinates.");
        }
        return incidents.stream()
                .map(report -> new NearbyIncident(report,
                        distanceKm(latitude, longitude, report.getLatitude(), report.getLongitude())))
                .sorted(Comparator.comparingDouble(NearbyIncident::distanceKm))
                .toList();
    }

    @Transactional
    public AdoptionApplication submitAdoption(String applicantEmail, Long animalId, AdoptionType type,
                                              String compatibilityNotes) {
        return submitAdoption(applicantEmail, animalId, type, compatibilityNotes,
                "Not provided", "Not provided", null, null);
    }

    @Transactional
    public AdoptionApplication submitAdoption(
            String applicantEmail, Long animalId, AdoptionType type, String compatibilityNotes,
            String householdDetails, String petExperience, LocalDateTime meetGreetAt, String meetGreetFormat) {
        if (animalId == null) {
            throw new IllegalArgumentException("Choose an available animal.");
        }
        if (compatibilityNotes == null || compatibilityNotes.isBlank() || compatibilityNotes.length() > 2000) {
            throw new IllegalArgumentException("Add a short note about your home and compatibility.");
        }
        if (householdDetails == null || householdDetails.isBlank() || householdDetails.length() > 1000
                || petExperience == null || petExperience.isBlank() || petExperience.length() > 1000) {
            throw new IllegalArgumentException("Complete the household and pet experience screening questions.");
        }
        if ((meetGreetAt == null) != (meetGreetFormat == null || meetGreetFormat.isBlank())
                || (meetGreetAt != null && !meetGreetAt.isAfter(LocalDateTime.now()))
                || (meetGreetFormat != null && !List.of("ONLINE", "IN_PERSON").contains(meetGreetFormat))) {
            throw new IllegalArgumentException("Choose a future meet-and-greet time and valid meeting format.");
        }
        ShelterAnimal animal = animalRepository.findById(animalId)
                .filter(ShelterAnimal::isAvailable)
                .filter(candidate -> candidate.getStatus() == ShelterStatus.IN_CARE)
                .filter(candidate -> !candidate.isInQuarantine())
                .orElseThrow(() -> new IllegalArgumentException(
                        "That animal is not currently available for applications."));
        AdoptionApplication application = adoptionRepository.save(new AdoptionApplication(
                applicantEmail, animal.getName(), animal.getId(), type, compatibilityNotes.trim(),
                householdDetails.trim(), petExperience.trim(), meetGreetAt, meetGreetFormat));
        application.getStatusHistory().add(new AdoptionStatusEvent(application, AdoptionStage.SUBMITTED));
        return adoptionRepository.save(application);
    }

    @Transactional(readOnly = true)
    public List<AdoptionApplication> citizenApplications(String email) {
        List<AdoptionApplication> applications =
                adoptionRepository.findByApplicantEmailOrderByCreatedAtDesc(email);
        applications.forEach(application -> application.getStatusHistory().size());
        return applications;
    }

    @Transactional
    public List<AdoptionApplication> shelterApplications(Long shelterAccountId) {
        List<Long> animalIds = shelterAnimalsForShelter(shelterAccountId).stream()
                .map(ShelterAnimal::getId)
                .toList();
        return applicationsForAnimalIds(animalIds);
    }

    @Transactional
    public void updateAdoptionStatus(
            Long id, Long shelterAccountId, String recordedBy,
            AdoptionStatus status, String placementAgreementReference) {
        updateAdoptionStage(id, shelterAccountId, AdoptionStage.valueOf(status.name()),
                null, null, placementAgreementReference, recordedBy);
    }

    @Transactional
    public void updateAdoptionStatus(
            Long id, Long shelterAccountId, AdoptionStage stage, LocalDateTime meetGreetAt,
            String meetGreetFormat, String placementAgreementReference, String recordedBy) {
        updateAdoptionStage(
                id, shelterAccountId, stage, meetGreetAt, meetGreetFormat, placementAgreementReference, recordedBy);
    }

    private void updateAdoptionStage(
            Long id, Long shelterAccountId, AdoptionStage stage, LocalDateTime meetGreetAt,
            String meetGreetFormat, String placementAgreementReference, String recordedBy) {
        AdoptionApplication application = adoptionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Adoption application not found."));
        ShelterAnimal animal = ownedShelterAnimal(application.getAnimalId(), shelterAccountId);
        if (stage == AdoptionStage.MEET_AND_GREET_SCHEDULED
                && (meetGreetAt == null || meetGreetFormat == null
                || !List.of("ONLINE", "IN_PERSON").contains(meetGreetFormat)
                || !meetGreetAt.isAfter(LocalDateTime.now()))) {
            throw new IllegalArgumentException("Choose a future meet-and-greet time and format.");
        }
        if (application.getStatus() == AdoptionStatus.APPROVED && stage != AdoptionStage.APPROVED) {
            throw new IllegalArgumentException("An approved placement decision cannot be changed.");
        }
        if (application.getStatus() == AdoptionStatus.APPROVED) {
            return;
        }
        if (!canAdvanceAdoptionStage(application.getStage(), stage)) {
            throw new IllegalArgumentException("Move the application through screening before changing its stage.");
        }
        if (stage == AdoptionStage.APPROVED) {
            if (placementAgreementReference == null || placementAgreementReference.isBlank()
                    || placementAgreementReference.length() > 120) {
                throw new IllegalArgumentException(
                        "Enter the signed placement agreement reference before approving this application.");
            }
            if (!animal.isAvailable() || animal.getStatus() != ShelterStatus.IN_CARE
                    || animal.isInQuarantine() || animal.isOnLegalHold()) {
                throw new IllegalArgumentException("This animal is not cleared for placement.");
            }
            animal.updateStatus(application.getType() == AdoptionType.FOSTER
                    ? ShelterStatus.FOSTERED : ShelterStatus.ADOPTED);
        }
        if (meetGreetAt != null && meetGreetFormat != null
                && List.of("ONLINE", "IN_PERSON").contains(meetGreetFormat)
                && meetGreetAt.isAfter(LocalDateTime.now())) {
            application.scheduleMeetAndGreet(meetGreetAt, meetGreetFormat);
        }
        application.updateStage(stage,
                stage == AdoptionStage.APPROVED ? placementAgreementReference.trim() : null);
        application.getStatusHistory().add(new AdoptionStatusEvent(application, stage));
        if (stage == AdoptionStage.APPROVED) {
            shelterCareLogRepository.save(new ShelterCareLog(
                    animal, ShelterCareType.OTHER,
                    "Placement approved; agreement " + placementAgreementReference.trim(),
                    animal.getCurrentLocation(), recordedBy));
        }
    }

    @Transactional
    public ShelterAnimal intakeAnimal(String name, String species, String source, LocalDate intakeDate,
                                      LocalDate quarantineUntil, String vaccinationHistory,
                                      List<AnimalCompatibility> compatibilityTags, boolean available) {
        return intakeAnimal(name, species, source, intakeDate, quarantineUntil, vaccinationHistory,
                compatibilityTags, available, null, null, null);
    }

    @Transactional
    public ShelterAnimal intakeAnimal(
            String name, String species, String source, LocalDate intakeDate, LocalDate quarantineUntil,
            String vaccinationHistory, List<AnimalCompatibility> compatibilityTags, boolean available,
            String breed, String ageGroup, String size) {
        return intakeAnimal(name, species, source, intakeDate, quarantineUntil, vaccinationHistory,
                compatibilityTags, available, breed, ageGroup, size, null);
    }

    @Transactional
    public ShelterAnimal intakeAnimal(
            String name, String species, String source, LocalDate intakeDate, LocalDate quarantineUntil,
            String vaccinationHistory, List<AnimalCompatibility> compatibilityTags, boolean available,
            String breed, String ageGroup, String size, Long shelterAccountId) {
        Account shelter = shelterAccountId == null ? null : activeShelterAccount(shelterAccountId);
        long occupancy = shelterAccountId == null
                ? shelterOccupancy()
                : shelterOccupancy(shelterAccountId);
        long capacity = shelter == null ? shelterCapacity : capacityForShelter(shelter);
        if (occupancy >= capacity) {
            throw new IllegalArgumentException("Shelter capacity has been reached.");
        }
        if (name == null || name.isBlank() || name.length() > 80
                || species == null || species.isBlank() || species.length() > 50
                || source == null || source.isBlank() || source.length() > 254
                || vaccinationHistory == null || vaccinationHistory.length() > 2000
                || (breed != null && breed.length() > 80)
                || !isBlankOrAllowed(ageGroup, List.of("PUPPY_KITTEN", "YOUNG", "ADULT", "SENIOR"))
                || !isBlankOrAllowed(size, List.of("SMALL", "MEDIUM", "LARGE"))) {
            throw new IllegalArgumentException("Complete the animal intake fields using the indicated limits.");
        }
        if (intakeDate == null || intakeDate.isAfter(LocalDate.now())
                || (quarantineUntil != null && quarantineUntil.isBefore(intakeDate))) {
            throw new IllegalArgumentException("Enter a valid intake date and quarantine period.");
        }
        ShelterAnimal animal = new ShelterAnimal(
                name.trim(), species.trim(), source.trim(), intakeDate, quarantineUntil,
                vaccinationHistory.trim(), compatibilityTags == null ? List.of() : compatibilityTags,
                available);
        if (shelterAccountId != null) {
            animal.assignToShelter(shelterAccountId);
        }
        animal.updateAdoptionDetails(cleanOptional(breed), cleanOptional(ageGroup), cleanOptional(size));
        return animalRepository.save(animal);
    }

    @Transactional
    public ShelterAnimal intakeAnimal(
            String name, String species, String source, LocalDate intakeDate, LocalDate quarantineUntil,
            String vaccinationHistory, List<AnimalCompatibility> compatibilityTags, boolean available,
            String breed, String ageGroup, String size, Long shelterAccountId,
            String microchipId, String intakeNotes, LocalDate legalHoldUntil,
            String currentLocation, String assignedCaregiver, MultipartFile intakePhoto) throws IOException {
        String cleanedMicrochipId = cleanOptional(microchipId);
        if (cleanedMicrochipId != null) {
            cleanedMicrochipId = cleanedMicrochipId.toUpperCase(Locale.ROOT);
            if (cleanedMicrochipId.length() > 64
                    || animalRepository.existsByMicrochipIdIgnoreCase(cleanedMicrochipId)) {
                throw new IllegalArgumentException("Enter a unique microchip ID of 64 characters or fewer.");
            }
        }
        if ((intakeNotes != null && intakeNotes.length() > 2000)
                || (currentLocation != null && currentLocation.length() > 120)
                || (assignedCaregiver != null && assignedCaregiver.length() > 100)) {
            throw new IllegalArgumentException("Check the intake notes, location, and caregiver fields.");
        }
        byte[] photoData = null;
        String photoContentType = null;
        if (intakePhoto != null && !intakePhoto.isEmpty()) {
            photoContentType = intakePhoto.getContentType();
            if (intakePhoto.getSize() > MAX_PHOTO_BYTES) {
                throw new IllegalArgumentException("Intake photos must be 5 MB or smaller.");
            }
            if (photoContentType == null
                    || !ALLOWED_IMAGE_TYPES.contains(photoContentType.toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("Upload a JPEG, PNG, WebP, or GIF intake photo.");
            }
            photoData = intakePhoto.getBytes();
        }

        if (available && ((quarantineUntil != null && quarantineUntil.isAfter(LocalDate.now()))
                || (legalHoldUntil != null && !legalHoldUntil.isBefore(LocalDate.now())))) {
            throw new IllegalArgumentException("Animals under quarantine or legal hold cannot be listed.");
        }
        ShelterAnimal animal = intakeAnimal(name, species, source, intakeDate, quarantineUntil,
                vaccinationHistory, compatibilityTags, available, breed, ageGroup, size, shelterAccountId);
        animal.updateIntakeDetails(
                cleanedMicrochipId, cleanOptional(intakeNotes), legalHoldUntil,
                cleanOptional(currentLocation), cleanOptional(assignedCaregiver), photoData, photoContentType);
        return animalRepository.save(animal);
    }

    @Transactional(readOnly = true)
    public List<ShelterAnimal> shelterAnimalsForShelter(Long shelterAccountId) {
        activeShelterAccount(shelterAccountId);
        return animalRepository.findByShelterAccountIdOrderByIntakeDateDesc(shelterAccountId);
    }

    public List<ShelterAnimal> allShelterAnimals() {
        return animalRepository.findAllByOrderByIntakeDateDesc();
    }

    @Transactional(readOnly = true)
    public List<ShelterAnimal> unassignedShelterAnimals() {
        return animalRepository.findByShelterAccountIdIsNullOrderByIntakeDateDesc();
    }

    @Transactional(readOnly = true)
    public Map<Long, List<ShelterCareLog>> shelterCareLogs(Collection<Long> animalIds) {
        if (animalIds == null || animalIds.isEmpty()) {
            return Map.of();
        }
        return shelterCareLogRepository.findAllByAnimal_IdInOrderByCreatedAtDesc(animalIds).stream()
                .collect(Collectors.groupingBy(
                        ShelterCareLog::getAnimalId, LinkedHashMap::new, Collectors.toList()));
    }

    private List<AdoptionApplication> applicationsForAnimalIds(Collection<Long> animalIds) {
        if (animalIds.isEmpty()) {
            return List.of();
        }
        List<AdoptionApplication> applications =
                adoptionRepository.findAllByAnimalIdInOrderByCreatedAtDesc(animalIds);
        applications.forEach(application -> application.getStatusHistory().size());
        return applications;
    }

    @Transactional
    public void addShelterCareLog(
            Long animalId, Long shelterAccountId, String recordedBy, ShelterCareType type,
            String notes, String currentLocation, String assignedCaregiver) {
        ShelterAnimal animal = ownedShelterAnimal(animalId, shelterAccountId);
        if (type == null || notes == null || notes.isBlank() || notes.length() > 2000
                || (currentLocation != null && currentLocation.length() > 120)
                || (assignedCaregiver != null && assignedCaregiver.length() > 100)) {
            throw new IllegalArgumentException("Add a care type and note within the allowed limits.");
        }
        String location = cleanOptional(currentLocation);
        String caregiver = cleanOptional(assignedCaregiver);
        animal.updateCareAssignment(location, caregiver);
        shelterCareLogRepository.save(new ShelterCareLog(
                animal, type, notes.trim(), animal.getCurrentLocation(), recordedBy));
    }

    @Transactional(readOnly = true)
    public ShelterAnimal shelterAnimalPhoto(Long animalId, Long shelterAccountId) {
        ShelterAnimal animal = animalRepository.findById(animalId)
                .orElseThrow(() -> new IllegalArgumentException("Shelter animal not found."));
        activeShelterAccount(shelterAccountId);
        if (!shelterAccountId.equals(animal.getShelterAccountId())) {
            throw new AccessDeniedException("This animal is not assigned to your shelter.");
        }
        if (animal.getIntakePhotoData() == null) {
            throw new IllegalArgumentException("No intake photo is available.");
        }
        return animal;
    }

    private ShelterAnimal ownedShelterAnimal(Long animalId, Long shelterAccountId) {
        activeShelterAccount(shelterAccountId);
        ShelterAnimal animal = animalRepository.findById(animalId)
                .orElseThrow(() -> new IllegalArgumentException("Shelter animal not found."));
        if (!shelterAccountId.equals(animal.getShelterAccountId())) {
            throw new AccessDeniedException("This animal is not assigned to your shelter.");
        }
        return animal;
    }

    public List<ShelterAnimal> availableAnimals() {
        return availableAnimals(List.of());
    }

    public List<ShelterAnimal> availableAnimals(List<AnimalCompatibility> compatibilityTags) {
        Set<AnimalCompatibility> requestedTags = compatibilityTags == null ? Set.of()
                : Set.copyOf(compatibilityTags);
        return animalRepository.findByAvailableTrueOrderByNameAsc().stream()
                .filter(animal -> animal.getStatus() == ShelterStatus.IN_CARE)
                .filter(animal -> !animal.isInQuarantine())
                .filter(animal -> !animal.isOnLegalHold())
                .filter(animal -> animal.matchesAnyCompatibilityTag(requestedTags))
                .toList();
    }

    public List<ShelterAnimal> recommendedAnimals(com.resqpaw.account.Account account) {
        return availableAnimals().stream()
                .sorted(Comparator.comparingInt((ShelterAnimal animal) -> preferenceScore(account, animal))
                        .reversed()
                        .thenComparing(ShelterAnimal::getName))
                .toList();
    }

    public List<ShelterAnimal> recommendedAnimals(
            com.resqpaw.account.Account account, List<AnimalCompatibility> compatibilityTags) {
        return availableAnimals(compatibilityTags).stream()
                .sorted(Comparator.comparingInt((ShelterAnimal animal) -> preferenceScore(account, animal))
                        .reversed()
                        .thenComparing(ShelterAnimal::getName))
                .toList();
    }

    @Transactional
    public void updatePetPreferences(
            String email, String species, String ageGroup, String size, String breed, String temperament) {
        if (!isBlankOrAllowed(species, List.of("DOG", "CAT", "ANY"))
                || !isBlankOrAllowed(ageGroup, List.of("PUPPY_KITTEN", "YOUNG", "ADULT", "SENIOR", "ANY"))
                || !isBlankOrAllowed(size, List.of("SMALL", "MEDIUM", "LARGE", "ANY"))
                || (breed != null && breed.length() > 80)
                || !isBlankOrAllowed(temperament,
                        java.util.Arrays.stream(AnimalCompatibility.values()).map(Enum::name).toList())) {
            throw new IllegalArgumentException("Choose valid pet preferences.");
        }
        Account account = accountRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("The authenticated account no longer exists."));
        account.updatePetPreferences(
                cleanOptional(species), cleanOptional(ageGroup), cleanOptional(size),
                cleanOptional(breed), cleanOptional(temperament));
        accountRepository.save(account);
    }

    @Transactional
    public LostFoundPet submitLostFoundPet(
            String ownerEmail, String publicContactEmail, LostFoundStatus status, String name, String species, String breed,
            String description, String location, LocalDate lastSeenDate,
            Double latitude, Double longitude, MultipartFile photo) throws IOException {
        if (status == null || status == LostFoundStatus.REUNITED
                || isBlankOrTooLong(name, 80) || isBlankOrTooLong(species, 50)
                || (breed != null && breed.length() > 80)
                || publicContactEmail == null || publicContactEmail.length() > 254
                || !publicContactEmail.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
                || isBlankOrTooLong(description, 2000) || isBlankOrTooLong(location, 300)
                || lastSeenDate == null || lastSeenDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Complete the pet details, location, and a valid last-seen date.");
        }
        if ((latitude == null) != (longitude == null)
                || (latitude != null && (!Double.isFinite(latitude) || latitude < -90 || latitude > 90))
                || (longitude != null && (!Double.isFinite(longitude) || longitude < -180 || longitude > 180))) {
            throw new IllegalArgumentException("Enter valid GPS coordinates or leave both coordinates blank.");
        }
        byte[] imageData = null;
        String contentType = null;
        if (photo != null && !photo.isEmpty()) {
            contentType = photo.getContentType();
            if (photo.getSize() > MAX_PHOTO_BYTES) {
                throw new IllegalArgumentException("Pet photos must be 5 MB or smaller.");
            }
            if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("Upload a JPEG, PNG, WebP, or GIF pet photo.");
            }
            imageData = photo.getBytes();
        }
        return lostFoundRepository.save(new LostFoundPet(
                ownerEmail, publicContactEmail.trim(), status, name.trim(), species.trim(), cleanOptional(breed),
                description.trim(), location.trim(), lastSeenDate, latitude, longitude, imageData, contentType));
    }

    public List<LostFoundPet> lostFoundPets() {
        return lostFoundRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public void markPetReunited(Long id, String ownerEmail) {
        LostFoundPet pet = lostFoundRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Lost/found pet listing not found."));
        if (!pet.getOwnerEmail().equalsIgnoreCase(ownerEmail)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "You cannot update another resident's lost/found listing.");
        }
        pet.markReunited();
    }

    @Transactional(readOnly = true)
    public LostFoundPet findLostFoundPet(Long id) {
        return lostFoundRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Lost/found pet listing not found."));
    }

    @Transactional
    public ForumPost createForumPost(
            String authorEmail, ForumCategory category, String title, String body) {
        Account author = accountRepository.findByEmail(authorEmail)
                .orElseThrow(() -> new IllegalStateException("The authenticated account no longer exists."));
        if (category == null || isBlankOrTooLong(title, 120)
                || isBlankOrTooLong(body, 4000)) {
            throw new IllegalArgumentException("Add a category, a title, and a discussion in the allowed length.");
        }
        return forumPostRepository.save(new ForumPost(
                author.getEmail(), author.getName(), category, title.trim(), body.trim()));
    }

    @Transactional
    public void replyToForumPost(Long postId, String authorEmail, String body) {
        if (isBlankOrTooLong(body, 2000)) {
            throw new IllegalArgumentException("Replies must be between 1 and 2,000 characters.");
        }
        Account author = accountRepository.findByEmail(authorEmail)
                .orElseThrow(() -> new IllegalStateException("The authenticated account no longer exists."));
        ForumPost post = forumPostRepository.findById(postId)
                .orElseThrow(() -> new IllegalArgumentException("Discussion not found."));
        post.addReply(new ForumReply(post, author.getEmail(), author.getName(), body.trim()));
    }

    @Transactional(readOnly = true)
    public List<ForumPost> recentForumPosts() {
        List<ForumPost> posts = forumPostRepository.findTop20ByOrderByCreatedAtDesc();
        posts.forEach(post -> post.getReplies().size());
        return posts;
    }

    public long shelterCapacity() {
        return shelterCapacity;
    }

    public long shelterOccupancy() {
        return animalRepository.countByStatus(ShelterStatus.IN_CARE);
    }

    @Transactional(readOnly = true)
    public List<ShelterCapacitySummary> shelterCapacitySummaries() {
        return accountRepository.findByRoleAndArchivedFalseOrderByCreatedAtAsc(AccountRole.SHELTER_ADMIN).stream()
                .map(account -> {
                    long occupancy = shelterOccupancy(account.getId());
                    long capacity = capacityForShelter(account);
                    return new ShelterCapacitySummary(
                            account.getId(), account.getName(), occupancy, capacity,
                            Math.max(0, capacity - occupancy));
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public long shelterCapacity(Long shelterAccountId) {
        return capacityForShelter(activeShelterAccount(shelterAccountId));
    }

    @Transactional(readOnly = true)
    public long shelterOccupancy(Long shelterAccountId) {
        activeShelterAccount(shelterAccountId);
        return animalRepository.countByShelterAccountIdAndStatus(shelterAccountId, ShelterStatus.IN_CARE);
    }

    @Transactional(readOnly = true)
    public long unassignedShelterOccupancy() {
        return animalRepository.countByShelterAccountIdIsNullAndStatus(ShelterStatus.IN_CARE);
    }

    @Transactional
    public void updateShelterCapacity(Long shelterAccountId, int capacity) {
        if (capacity < 0) {
            throw new IllegalArgumentException("Shelter capacity cannot be negative.");
        }
        activeShelterAccount(shelterAccountId).updateShelterCapacity(capacity);
    }

    private Account activeShelterAccount(Long shelterAccountId) {
        if (shelterAccountId == null) {
            throw new IllegalArgumentException("Choose an active shelter.");
        }
        Account account = accountRepository.findById(shelterAccountId)
                .filter(candidate -> candidate.getRole() == AccountRole.SHELTER_ADMIN && !candidate.isArchived())
                .orElseThrow(() -> new IllegalArgumentException("Choose an active shelter."));
        return account;
    }

    private long capacityForShelter(Account shelter) {
        return shelter.getShelterCapacity() == null ? shelterCapacity : shelter.getShelterCapacity();
    }

    @Transactional
    public void updateMedicalRecord(
            Long id, Long shelterAccountId, String recordedBy,
            LocalDate quarantineUntil, LocalDate legalHoldUntil, String vaccinationHistory) {
        ShelterAnimal animal = ownedShelterAnimal(id, shelterAccountId);
        if (vaccinationHistory == null || vaccinationHistory.length() > 2000
                || (quarantineUntil != null && quarantineUntil.isBefore(animal.getIntakeDate()))) {
            throw new IllegalArgumentException("Enter a valid vaccination history and quarantine end date.");
        }
        animal.updateMedicalRecord(quarantineUntil, vaccinationHistory.trim());
        animal.updateLegalHoldUntil(legalHoldUntil);
        if (animal.isInQuarantine() || animal.isOnLegalHold()) {
            animal.setAvailable(false);
        }
        shelterCareLogRepository.save(new ShelterCareLog(
                animal, ShelterCareType.MEDICAL,
                vaccinationHistory.isBlank() ? "Medical, quarantine, or legal-hold record updated."
                        : vaccinationHistory.trim(),
                animal.getCurrentLocation(), recordedBy));
    }

    @Transactional
    public void updateShelterStatus(
            Long id, Long shelterAccountId, String recordedBy,
            ShelterStatus status, String outcomeNote) {
        ShelterAnimal animal = ownedShelterAnimal(id, shelterAccountId);
        if (status == null) {
            throw new IllegalArgumentException("Choose a valid placement status.");
        }
        if (status == ShelterStatus.ADOPTED || status == ShelterStatus.FOSTERED) {
            throw new IllegalArgumentException(
                    "Complete adoption and foster placements through their application or foster workflow.");
        }
        ShelterStatus previousStatus = animal.getStatus();
        if (previousStatus != ShelterStatus.IN_CARE && status != previousStatus) {
            throw new IllegalArgumentException("A completed placement outcome cannot be changed here.");
        }
        if (previousStatus != status && status != ShelterStatus.IN_CARE
                && (outcomeNote == null || outcomeNote.isBlank() || outcomeNote.length() > 500)) {
            throw new IllegalArgumentException(
                    "Add an outcome note of 500 characters or fewer before closing the shelter record.");
        }
        animal.updateStatus(status);
        if (previousStatus != status) {
            shelterCareLogRepository.save(new ShelterCareLog(
                    animal, ShelterCareType.OTHER,
                    "Placement status changed from " + previousStatus + " to " + status
                            + (outcomeNote == null || outcomeNote.isBlank() ? "" : ": " + outcomeNote.trim()),
                    animal.getCurrentLocation(), recordedBy));
        }
    }

    @Transactional
    public void updateAnimalAvailability(Long id, Long shelterAccountId, boolean available) {
        ShelterAnimal animal = ownedShelterAnimal(id, shelterAccountId);
        if (animal.getStatus() != ShelterStatus.IN_CARE) {
            throw new IllegalArgumentException("Only animals currently in care can be listed.");
        }
        if (available && (animal.isInQuarantine() || animal.isOnLegalHold())) {
            throw new IllegalArgumentException("Animals under quarantine or legal hold cannot be listed.");
        }
        animal.setAvailable(available);
    }

    @Transactional
    public PartnerProgram createPartnerProgram(String organizationEmail, String type, String title, String details) {
        return createPartnerProgram(organizationEmail, type, title, details, null);
    }

    @Transactional
    public PartnerProgram createPartnerProgram(
            String organizationEmail, String type, String title, String details, LocalDate scheduledFor) {
        if (!PARTNER_PROGRAM_TYPES.contains(type)
                || title == null || title.isBlank() || title.length() > 120
                || details == null || details.isBlank() || details.length() > 2000) {
            throw new IllegalArgumentException("Enter a valid program type, title, and details.");
        }
        if (List.of("ADOPTION_DRIVE", "OUTREACH").contains(type) && scheduledFor == null) {
            throw new IllegalArgumentException("Choose a date for the outreach or adoption event.");
        }
        return programRepository.save(new PartnerProgram(
                organizationEmail, type, title.trim(), details.trim(), scheduledFor));
    }

    public List<PartnerProgram> allPartnerPrograms() {
        return programRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public void updatePartnerProgramStatus(Long id, String status) {
        if (!PARTNER_STATUSES.contains(status)) {
            throw new IllegalArgumentException("Choose a valid program status.");
        }
        PartnerProgram program = programRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Partner program not found."));
        program.updateStatus(status);
    }

    public List<ShelterAnimal> fosterEligibleAnimals() {
        return animalRepository.findAllByOrderByIntakeDateDesc().stream()
                .filter(animal -> animal.getStatus() == ShelterStatus.IN_CARE)
                .filter(animal -> !animal.isInQuarantine())
                .filter(animal -> !animal.isOnLegalHold())
                .filter(animal -> !fosterAssignmentRepository.existsByAnimalIdAndStatus(animal.getId(), "ACTIVE"))
                .toList();
    }

    public List<FosterCaregiver> allFosterCaregivers() {
        return fosterCaregiverRepository.findAllByOrderByNameAsc();
    }

    public long activeFosterCount(Long caregiverId) {
        return fosterAssignmentRepository.countByCaregiverIdAndStatus(caregiverId, "ACTIVE");
    }

    public List<FosterAssignment> allFosterAssignments() {
        return fosterAssignmentRepository.findAllByOrderByAssignedAtDesc();
    }

    @Transactional
    public FosterCaregiver registerFosterCaregiver(
            String organizationEmail, String name, String contactEmail, String location, int capacity) {
        if (name == null || name.isBlank() || name.length() > 100
                || contactEmail == null || contactEmail.length() > 254 || !contactEmail.contains("@")
                || location == null || location.isBlank() || location.length() > 160
                || capacity < 1 || capacity > 50) {
            throw new IllegalArgumentException(
                    "Enter a caregiver name, valid contact email, location, and capacity from 1 to 50.");
        }
        return fosterCaregiverRepository.save(new FosterCaregiver(
                organizationEmail, name.trim(), contactEmail.trim(), location.trim(), capacity));
    }

    @Transactional
    public void updateFosterCaregiverVerification(Long caregiverId, boolean verified) {
        FosterCaregiver caregiver = fosterCaregiverRepository.findById(caregiverId)
                .orElseThrow(() -> new IllegalArgumentException("Foster caregiver not found."));
        if (!verified && fosterAssignmentRepository.countByCaregiverIdAndStatus(caregiverId, "ACTIVE") > 0) {
            throw new IllegalArgumentException("Complete active foster placements before revoking verification.");
        }
        caregiver.setVerified(verified);
    }

    @Transactional
    public FosterAssignment assignAnimalToFoster(Long caregiverId, Long animalId) {
        FosterCaregiver caregiver = fosterCaregiverRepository.findById(caregiverId)
                .orElseThrow(() -> new IllegalArgumentException("Foster caregiver not found."));
        if (!caregiver.isVerified()) {
            throw new IllegalArgumentException("Only verified foster caregivers can receive animals.");
        }
        if (fosterAssignmentRepository.countByCaregiverIdAndStatus(caregiverId, "ACTIVE") >= caregiver.getCapacity()) {
            throw new IllegalArgumentException("This foster caregiver has reached their hosting capacity.");
        }
        ShelterAnimal animal = animalRepository.findById(animalId)
                .orElseThrow(() -> new IllegalArgumentException("Shelter animal not found."));
        if (animal.getStatus() != ShelterStatus.IN_CARE || animal.isInQuarantine() || animal.isOnLegalHold()
                || fosterAssignmentRepository.existsByAnimalIdAndStatus(animalId, "ACTIVE")) {
            throw new IllegalArgumentException("Choose an unassigned animal that is cleared and in shelter care.");
        }
        animal.updateStatus(ShelterStatus.FOSTERED);
        return fosterAssignmentRepository.save(new FosterAssignment(
                caregiver.getId(), animal.getId(), animal.getName(), caregiver.getName()));
    }

    @Transactional
    public void completeFosterAssignment(Long assignmentId) {
        FosterAssignment assignment = fosterAssignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new IllegalArgumentException("Foster placement not found."));
        if (!assignment.getStatus().equals("ACTIVE")) {
            throw new IllegalArgumentException("This foster placement is already complete.");
        }
        ShelterAnimal animal = animalRepository.findById(assignment.getAnimalId())
                .orElseThrow(() -> new IllegalArgumentException("Shelter animal not found."));
        assignment.complete();
        animal.updateStatus(ShelterStatus.IN_CARE);
    }

    public List<PartnerVolunteer> allPartnerVolunteers() {
        return partnerVolunteerRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public PartnerVolunteer onboardVolunteer(
            String organizationEmail, String name, String email, String phone, String interests) {
        if (name == null || name.isBlank() || name.length() > 100
                || email == null || email.length() > 254 || !email.contains("@")
                || isBlankOrTooLong(phone, 40)
                || interests == null || interests.isBlank() || interests.length() > 1000) {
            throw new IllegalArgumentException("Enter a volunteer name, valid email, and interests.");
        }
        return partnerVolunteerRepository.save(new PartnerVolunteer(
                organizationEmail, name.trim(), email.trim(), cleanOptional(phone), interests.trim()));
    }

    @Transactional
    public void updatePartnerVolunteerStatus(Long volunteerId, String status) {
        if (!VOLUNTEER_STATUSES.contains(status)) {
            throw new IllegalArgumentException("Choose a valid volunteer status.");
        }
        PartnerVolunteer volunteer = partnerVolunteerRepository.findById(volunteerId)
                .orElseThrow(() -> new IllegalArgumentException("Volunteer record not found."));
        volunteer.updateStatus(status);
    }

    public List<SharedAidListing> allSharedAidListings() {
        return sharedAidListingRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public SharedAidListing createSharedAidListing(
            String organizationEmail, String direction, String category, String item,
            String quantity, String location, String details) {
        if (!AID_DIRECTIONS.contains(direction)
                || category == null || category.isBlank() || category.length() > 40
                || item == null || item.isBlank() || item.length() > 120
                || quantity == null || quantity.isBlank() || quantity.length() > 80
                || location == null || location.isBlank() || location.length() > 160
                || details == null || details.isBlank() || details.length() > 1000) {
            throw new IllegalArgumentException("Complete each shared resource listing field with valid values.");
        }
        return sharedAidListingRepository.save(new SharedAidListing(
                organizationEmail, direction, category.trim(), item.trim(),
                quantity.trim(), location.trim(), details.trim()));
    }

    @Transactional
    public void updateSharedAidStatus(Long listingId, String status) {
        if (!AID_STATUSES.contains(status)) {
            throw new IllegalArgumentException("Choose a valid shared aid status.");
        }
        SharedAidListing listing = sharedAidListingRepository.findById(listingId)
                .orElseThrow(() -> new IllegalArgumentException("Shared aid listing not found."));
        listing.updateStatus(status);
    }

    public long incidentCount(IncidentStatus status) {
        return incidentRepository.countByStatus(status);
    }

    public long incidentCountSince(Instant cutoff) {
        return incidentRepository.countByCreatedAtGreaterThanEqual(cutoff);
    }

    public long adoptionApplicationCount() {
        return adoptionRepository.count();
    }

    public double averageDispatchResponseMinutes() {
        return incidentRepository.findAll().stream()
                .filter(report -> report.getDispatchedAt() != null)
                .mapToLong(report -> Math.max(0,
                        Duration.between(report.getCreatedAt(), report.getDispatchedAt()).toSeconds()))
                .average()
                .orElse(0) / 60.0;
    }

    private static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double latDifference = Math.toRadians(lat2 - lat1);
        double lonDifference = Math.toRadians(lon2 - lon1);
        double a = Math.sin(latDifference / 2) * Math.sin(latDifference / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDifference / 2) * Math.sin(lonDifference / 2);
        return 6371 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private static int preferenceScore(com.resqpaw.account.Account account, ShelterAnimal animal) {
        int score = 0;
        if (matches(account.getPreferredSpecies(), animal.getSpecies())) score += 4;
        if (matches(account.getPreferredAgeGroup(), animal.getAgeGroup())) score += 3;
        if (matches(account.getPreferredSize(), animal.getSize())) score += 3;
        if (matchesBreed(account.getPreferredBreed(), animal.getBreed())) score += 2;
        if (animal.getCompatibilityTags().stream().anyMatch(tag ->
                tag.name().equals(account.getPreferredTemperament()))) score += 2;
        return score;
    }

    private static boolean matches(String preference, String value) {
        return preference != null && value != null
                && !preference.isBlank()
                && !preference.equalsIgnoreCase("ANY")
                && (preference.equalsIgnoreCase(value)
                || (preference.equalsIgnoreCase("DOG") && value.equalsIgnoreCase("Dogs"))
                || (preference.equalsIgnoreCase("CAT") && value.equalsIgnoreCase("Cats")));
    }

    private static boolean matchesBreed(String preference, String value) {
        return preference != null && value != null && !preference.isBlank()
                && value.toLowerCase(Locale.ROOT).contains(preference.trim().toLowerCase(Locale.ROOT));
    }

    private static String cleanOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static boolean isBlankOrAllowed(String value, List<String> allowedValues) {
        return value == null || value.isBlank() || allowedValues.contains(value);
    }

    private static boolean isBlankOrTooLong(String value, int maxLength) {
        return value == null || value.isBlank() || value.length() > maxLength;
    }

    private static boolean exceedsLength(String value, int maxLength) {
        return value != null && value.length() > maxLength;
    }

    private static boolean canAdvanceAdoptionStage(AdoptionStage current, AdoptionStage next) {
        return switch (current) {
            case SUBMITTED -> next == AdoptionStage.IN_REVIEW || next == AdoptionStage.DECLINED;
            case IN_REVIEW -> next == AdoptionStage.IN_REVIEW
                    || next == AdoptionStage.MEET_AND_GREET_SCHEDULED
                    || next == AdoptionStage.APPROVED
                    || next == AdoptionStage.DECLINED;
            case MEET_AND_GREET_SCHEDULED -> next == AdoptionStage.IN_REVIEW
                    || next == AdoptionStage.MEET_AND_GREET_SCHEDULED
                    || next == AdoptionStage.APPROVED
                    || next == AdoptionStage.DECLINED;
            case DECLINED -> next == AdoptionStage.IN_REVIEW;
            case APPROVED -> next == AdoptionStage.APPROVED;
        };
    }

    private record ValidatedConditionPhoto(byte[] data, String contentType) {
    }
}
