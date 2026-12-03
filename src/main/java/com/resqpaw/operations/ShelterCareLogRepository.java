package com.resqpaw.operations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ShelterCareLogRepository extends JpaRepository<ShelterCareLog, Long> {

    List<ShelterCareLog> findAllByAnimal_IdInOrderByCreatedAtDesc(Collection<Long> animalIds);
}
