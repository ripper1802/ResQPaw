package com.resqpaw.operations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface AdoptionApplicationRepository extends JpaRepository<AdoptionApplication, Long> {

    List<AdoptionApplication> findByApplicantEmailOrderByCreatedAtDesc(String applicantEmail);

    List<AdoptionApplication> findAllByOrderByCreatedAtDesc();

    List<AdoptionApplication> findAllByAnimalIdInOrderByCreatedAtDesc(Collection<Long> animalIds);
}
