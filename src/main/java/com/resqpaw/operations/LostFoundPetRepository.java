package com.resqpaw.operations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LostFoundPetRepository extends JpaRepository<LostFoundPet, Long> {

    List<LostFoundPet> findAllByOrderByCreatedAtDesc();
}
