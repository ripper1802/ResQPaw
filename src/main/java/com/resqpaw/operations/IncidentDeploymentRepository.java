package com.resqpaw.operations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IncidentDeploymentRepository extends JpaRepository<IncidentDeployment, Long> {

    List<IncidentDeployment> findByResponderEmailOrderByCreatedAtDesc(String responderEmail);

    List<IncidentDeployment> findAllByOrderByCreatedAtDesc();

    List<IncidentDeployment> findByIncident_IdOrderByCreatedAtDesc(Long incidentId);

    List<IncidentDeployment> findAllByStatusIn(List<IncidentDeploymentStatus> statuses);

    Optional<IncidentDeployment> findFirstByIncident_IdAndStatusInOrderByCreatedAtDesc(
            Long incidentId, List<IncidentDeploymentStatus> statuses);

}
