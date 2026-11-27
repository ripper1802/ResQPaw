package com.resqpaw.operations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FosterAssignmentRepository extends JpaRepository<FosterAssignment, Long> {

    List<FosterAssignment> findAllByOrderByAssignedAtDesc();

    long countByCaregiverIdAndStatus(Long caregiverId, String status);

    boolean existsByAnimalIdAndStatus(Long animalId, String status);
}
