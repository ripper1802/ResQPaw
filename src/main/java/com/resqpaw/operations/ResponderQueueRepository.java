package com.resqpaw.operations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResponderQueueRepository extends JpaRepository<ResponderQueueEntry, Long> {

    List<ResponderQueueEntry> findAllByOrderByQueuePositionAsc();

    Optional<ResponderQueueEntry> findByResponderEmail(String responderEmail);
}
