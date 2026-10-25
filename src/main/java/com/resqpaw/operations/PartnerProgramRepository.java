package com.resqpaw.operations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PartnerProgramRepository extends JpaRepository<PartnerProgram, Long> {

    List<PartnerProgram> findAllByOrderByCreatedAtDesc();
}
