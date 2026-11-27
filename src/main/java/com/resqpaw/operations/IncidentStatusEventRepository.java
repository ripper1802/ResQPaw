package com.resqpaw.operations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentStatusEventRepository extends JpaRepository<IncidentStatusEvent, Long> {

    List<IncidentStatusEvent> findByIncident_IdOrderByChangedAtAsc(Long incidentId);
}
