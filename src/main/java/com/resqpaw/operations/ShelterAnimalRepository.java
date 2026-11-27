package com.resqpaw.operations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ShelterAnimalRepository extends JpaRepository<ShelterAnimal, Long> {

    List<ShelterAnimal> findAllByOrderByIntakeDateDesc();

    List<ShelterAnimal> findByAvailableTrueOrderByNameAsc();

    long countByStatus(ShelterStatus status);

    long countByShelterAccountIdAndStatus(Long shelterAccountId, ShelterStatus status);

    long countByShelterAccountIdIsNullAndStatus(ShelterStatus status);
}
