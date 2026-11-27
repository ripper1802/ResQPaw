package com.resqpaw.account;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, Long> {

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    Optional<Account> findByEmail(String email);

    List<Account> findByRoleAndArchivedFalseOrderByCreatedAtAsc(AccountRole role);

    long countByRole(AccountRole role);
}
