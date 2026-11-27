package com.resqpaw.operations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PartnerVolunteerRepository extends JpaRepository<PartnerVolunteer, Long> {

    List<PartnerVolunteer> findAllByOrderByCreatedAtDesc();
}
