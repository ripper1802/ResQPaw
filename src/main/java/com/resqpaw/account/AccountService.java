package com.resqpaw.account;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;

    public AccountService(AccountRepository accountRepository, PasswordEncoder passwordEncoder) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Account createAccount(AccountRegistrationForm form) {
        String email = form.getEmail().trim().toLowerCase(Locale.ROOT);
        if (accountRepository.existsByEmail(email)) {
            throw new DuplicateEmailException();
        }

        Account account = new Account(
                form.getName().trim(),
                email,
                passwordEncoder.encode(form.getPassword()),
                AccountRole.USER);
        return accountRepository.saveAndFlush(account);
    }

    @Transactional(readOnly = true)
    public Account findByEmail(String email) {
        return accountRepository.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> new IllegalStateException("The authenticated account no longer exists."));
    }

    @Transactional(readOnly = true)
    public List<Account> findAllAccounts() {
        return accountRepository.findAll();
    }

    @Transactional(readOnly = true)
    public long countAccounts() {
        return accountRepository.count();
    }

    @Transactional(readOnly = true)
    public long countByRole(AccountRole role) {
        return accountRepository.countByRole(role);
    }

    @Transactional
    public Account updateProfile(String currentEmail, AccountProfileForm form) {
        Account account = findByEmail(currentEmail);
        if (!passwordEncoder.matches(form.getCurrentPassword(), account.getPasswordHash())) {
            throw new InvalidCurrentPasswordException();
        }

        String email = normalizeEmail(form.getEmail());
        if (accountRepository.existsByEmailAndIdNot(email, account.getId())) {
            throw new DuplicateEmailException();
        }
        String newPassword = form.getNewPassword();
        if (newPassword != null && !newPassword.isBlank()) {
            if (newPassword.length() < 8) {
                throw new IllegalArgumentException("Your new password must be at least 8 characters.");
            }
            if (newPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new IllegalArgumentException("Your new password must use 72 UTF-8 bytes or fewer.");
            }
            account.updatePassword(passwordEncoder.encode(newPassword));
        }
        account.updateProfile(form.getName().trim(), email);
        return accountRepository.saveAndFlush(account);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
