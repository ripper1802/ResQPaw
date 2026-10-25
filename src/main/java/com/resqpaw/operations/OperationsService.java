package com.resqpaw.operations;

import com.resqpaw.account.Account;
import com.resqpaw.account.AccountRepository;
import jakarta.transaction.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class OperationsService {

    private static final int MAX_PHOTO_BYTES = 5 * 1024 * 1024;
    private static final List<String> ALLOWED_IMAGE_TYPES =
            List.of("image/jpeg", "image/png", "image/webp", "image/gif");
    private static final List<IncidentStatus> RESPONDER_FLOW = List.of(
            IncidentStatus.PENDING,
            IncidentStatus.DISPATCHED,
            IncidentStatus.EN_ROUTE,
            IncidentStatus.ANIMAL_SECURED,
            IncidentStatus.TRANSPORTING_TO_SHELTER,
            IncidentStatus.RESOLVED);
    private static final List<String> PARTNER_STATUSES = List.of("PLANNED", "COORDINATING", "COMPLETE");

    private final AccountRepository accountRepository;
    private final IncidentReportRepository incidentRepository;
    private final AdoptionApplicationRepository adoptionRepository;
    private final ShelterAnimalRepository animalRepository;
    private final PartnerProgramRepository programRepository;
    private final int shelterCapacity;

    public OperationsService(
            AccountRepository accountRepository,
            IncidentReportRepository incidentRepository,
            AdoptionApplicationRepository adoptionRepository,
            ShelterAnimalRepository animalRepository,
            PartnerProgramRepository programRepository,
            @Value("${resqpaw.shelter.capacity:100}") int shelterCapacity) {
        this.accountRepository = accountRepository;
        this.incidentRepository = incidentRepository;
        this.adoptionRepository = adoptionRepository;
        this.animalRepository = animalRepository;
        this.programRepository = programRepository;
        if (shelterCapacity < 0) {
            throw new IllegalArgumentException("Shelter capacity cannot be negative.");
        }
        this.shelterCapacity = shelterCapacity;
    }

    @Transactional
    public IncidentReport submitIncident(String reporterEmail, String description, double latitude, double longitude,
                                        MultipartFile photo) throws IOException {
        if (description == null || description.isBlank() || description.length() > 2000) {
            throw new IllegalArgumentException("Describe the incident in 1 to 2,000 characters.");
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
                throw new IllegalArgumentException("Photos must be 5 MB or smaller.");
            }
            if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("Upload a JPEG, PNG, WebP, or GIF image.");
            }
            photoData = photo.getBytes();
        }
        Account reporter = accountRepository.findByEmail(reporterEmail)
                .orElseThrow(() -> new IllegalStateException("The authenticated account no longer exists."));
        return incidentRepository.save(new IncidentReport(
                reporter.getEmail(), reporter.getName(), description.trim(), latitude, longitude,
                photoData, contentType));
    }

    public List<IncidentReport> citizenReports(String email) {
        return incidentRepository.findByReporterEmailOrderByCreatedAtDesc(email);
    }

    public List<IncidentReport> allIncidents() {
        return incidentRepository.findAllByOrderByCreatedAtDesc();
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
    public void updateIncidentStatus(Long id, IncidentStatus status) {
        IncidentReport report = incidentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Incident report not found."));
        int currentIndex = RESPONDER_FLOW.indexOf(report.getStatus());
        int nextIndex = RESPONDER_FLOW.indexOf(status);
        if (nextIndex != currentIndex + 1) {
            throw new IllegalArgumentException("Dispatch status must advance one step at a time.");
        }
        report.updateStatus(status);
    }

    @Transactional
    public AdoptionApplication submitAdoption(String applicantEmail, Long animalId, AdoptionType type,
                                              String compatibilityNotes) {
        if (animalId == null) {
            throw new IllegalArgumentException("Choose an available animal.");
        }
        if (compatibilityNotes == null || compatibilityNotes.isBlank() || compatibilityNotes.length() > 2000) {
            throw new IllegalArgumentException("Add a short note about your home and compatibility.");
        }
        ShelterAnimal animal = animalRepository.findById(animalId)
                .filter(ShelterAnimal::isAvailable)
                .filter(candidate -> candidate.getStatus() == ShelterStatus.IN_CARE)
                .filter(candidate -> !candidate.isInQuarantine())
                .orElseThrow(() -> new IllegalArgumentException(
                        "That animal is not currently available for applications."));
        return adoptionRepository.save(new AdoptionApplication(
                applicantEmail, animal.getName(), animal.getId(), type, compatibilityNotes.trim()));
    }

    public List<AdoptionApplication> citizenApplications(String email) {
        return adoptionRepository.findByApplicantEmailOrderByCreatedAtDesc(email);
    }

    public List<AdoptionApplication> allApplications() {
        return adoptionRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public void updateAdoptionStatus(Long id, AdoptionStatus status) {
        AdoptionApplication application = adoptionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Adoption application not found."));
        if (application.getStatus() == AdoptionStatus.APPROVED && status != AdoptionStatus.APPROVED) {
            throw new IllegalArgumentException("An approved placement decision cannot be changed.");
        }
        if (application.getStatus() == AdoptionStatus.APPROVED) {
            return;
        }
        if (status == AdoptionStatus.APPROVED) {
            ShelterAnimal animal = animalRepository.findById(application.getAnimalId())
                    .filter(candidate -> candidate.isAvailable()
                            && candidate.getStatus() == ShelterStatus.IN_CARE)
                    .filter(candidate -> !candidate.isInQuarantine())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "This animal is no longer available for placement."));
            animal.updateStatus(application.getType() == AdoptionType.FOSTER
                    ? ShelterStatus.FOSTERED : ShelterStatus.ADOPTED);
        }
        application.updateStatus(status);
    }

    @Transactional
    public ShelterAnimal intakeAnimal(String name, String species, String source, LocalDate intakeDate,
                                      LocalDate quarantineUntil, String vaccinationHistory,
                                      List<AnimalCompatibility> compatibilityTags, boolean available) {
        if (shelterOccupancy() >= shelterCapacity) {
            throw new IllegalArgumentException("Shelter capacity has been reached.");
        }
        if (name == null || name.isBlank() || name.length() > 80
                || species == null || species.isBlank() || species.length() > 50
                || source == null || source.isBlank() || source.length() > 254
                || vaccinationHistory == null || vaccinationHistory.length() > 2000) {
            throw new IllegalArgumentException("Complete the animal intake fields using the indicated limits.");
        }
        if (intakeDate == null || intakeDate.isAfter(LocalDate.now())
                || (quarantineUntil != null && quarantineUntil.isBefore(intakeDate))) {
            throw new IllegalArgumentException("Enter a valid intake date and quarantine period.");
        }
        return animalRepository.save(new ShelterAnimal(
                name.trim(), species.trim(), source.trim(), intakeDate, quarantineUntil,
                vaccinationHistory.trim(), compatibilityTags == null ? List.of() : compatibilityTags,
                available));
    }

    public List<ShelterAnimal> allShelterAnimals() {
        return animalRepository.findAllByOrderByIntakeDateDesc();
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
                .filter(animal -> animal.matchesAnyCompatibilityTag(requestedTags))
                .toList();
    }

    public long shelterCapacity() {
        return shelterCapacity;
    }

    public long shelterOccupancy() {
        return animalRepository.countByStatus(ShelterStatus.IN_CARE);
    }

    @Transactional
    public void updateMedicalRecord(Long id, LocalDate quarantineUntil, String vaccinationHistory) {
        ShelterAnimal animal = animalRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Shelter animal not found."));
        if (vaccinationHistory == null || vaccinationHistory.length() > 2000
                || (quarantineUntil != null && quarantineUntil.isBefore(animal.getIntakeDate()))) {
            throw new IllegalArgumentException("Enter a valid vaccination history and quarantine end date.");
        }
        animal.updateMedicalRecord(quarantineUntil, vaccinationHistory.trim());
    }

    @Transactional
    public void updateShelterStatus(Long id, ShelterStatus status) {
        ShelterAnimal animal = animalRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Shelter animal not found."));
        animal.updateStatus(status);
    }

    @Transactional
    public void updateAnimalAvailability(Long id, boolean available) {
        ShelterAnimal animal = animalRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Shelter animal not found."));
        if (animal.getStatus() != ShelterStatus.IN_CARE) {
            throw new IllegalArgumentException("Only animals currently in care can be listed.");
        }
        animal.setAvailable(available);
    }

    @Transactional
    public PartnerProgram createPartnerProgram(String organizationEmail, String type, String title, String details) {
        if (!List.of("RESCUE", "SPAY_NEUTER").contains(type)
                || title == null || title.isBlank() || title.length() > 120
                || details == null || details.isBlank() || details.length() > 2000) {
            throw new IllegalArgumentException("Enter a valid program type, title, and details.");
        }
        return programRepository.save(new PartnerProgram(
                organizationEmail, type, title.trim(), details.trim()));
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
}
