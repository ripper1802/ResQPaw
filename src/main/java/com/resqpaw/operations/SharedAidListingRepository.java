package com.resqpaw.operations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SharedAidListingRepository extends JpaRepository<SharedAidListing, Long> {

    List<SharedAidListing> findAllByOrderByCreatedAtDesc();
}
