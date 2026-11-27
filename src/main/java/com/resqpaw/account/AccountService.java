package com.resqpaw.account;

import com.resqpaw.operations.RoleAuditLog;
import com.resqpaw.operations.RoleAuditLogRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

@Service
public class AccountService {

    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_BYTES = 72;

    private final AccountRepository accountRepository;
    private final AccountProfilePictureRepository profilePictureRepository;
    private final PasswordEncoder passwordEncoder;
    private final RoleAuditLogRepository roleAuditLogRepository;

    public AccountService(
            AccountRepository accountRepository,
            AccountProfilePictureRepository profilePictureRepository,
            PasswordEncoder passwordEncoder,
            RoleAuditLogRepository roleAuditLogRepository) {
        this.accountRepository = accountRepository;
        this.profilePictureRepository = profilePictureRepository;
        this.passwordEncoder = passwordEncoder;
        this.roleAuditLogRepository = roleAuditLogRepository;
    }

    @Transactional
    public Account createAccount(AccountRegistrationForm form) {
        return createAccount(form, AccountRole.USER);
    }

    @Transactional
    public Account createAccount(AccountRegistrationForm form, AccountRole role, String actorEmail) {
        if (role == null || role == AccountRole.USER) {
            throw new IllegalArgumentException("System administrators can create staff and partner accounts only.");
        }
        Account account = createAccount(form, role);
        roleAuditLogRepository.save(new RoleAuditLog(
                actorEmail, account.getEmail(), "NONE", role.name()));
        return account;
    }

    private Account createAccount(AccountRegistrationForm form, AccountRole role) {
        String email = normalizeEmail(form.getEmail());
        validatePassword(form.getPassword(), "Your password must be between 8 and 72 characters.",
                "Your password must use 72 UTF-8 bytes or fewer.");
        if (accountRepository.existsByEmail(email)) {
            throw new DuplicateEmailException();
        }

        Account account = new Account(
                form.getName().trim(),
                email,
                passwordEncoder.encode(form.getPassword()),
                role);
        account.updatePetPreferences(
                cleanOptional(form.getPreferredSpecies()),
                cleanOptional(form.getPreferredAgeGroup()),
                cleanOptional(form.getPreferredSize()),
                cleanOptional(form.getPreferredBreed()),
                cleanOptional(form.getPreferredTemperament()));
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
    public Account assignRole(String targetEmail, AccountRole role, String actorEmail) {
        Account account = findByEmail(targetEmail);
        if (account.getEmail().equalsIgnoreCase(actorEmail)) {
            throw new IllegalArgumentException("You cannot change your own administrator role.");
        }
        AccountRole previousRole = account.getRole();
        if (previousRole != role) {
            account.updateRole(role);
            accountRepository.saveAndFlush(account);
            roleAuditLogRepository.save(new RoleAuditLog(
                    actorEmail, account.getEmail(), previousRole.name(), role.name()));
        }
        return account;
    }

    @Transactional
    public void archiveAccount(Long accountId, String actorEmail) {
        Account account = findById(accountId);
        ensureAccountCanBeRemoved(account, actorEmail);
        account.archive();
        accountRepository.saveAndFlush(account);
    }

    @Transactional
    public void restoreAccount(Long accountId) {
        Account account = findById(accountId);
        account.restore();
        accountRepository.saveAndFlush(account);
    }

    @Transactional
    public void deleteAccount(Long accountId, String actorEmail) {
        Account account = findById(accountId);
        ensureAccountCanBeRemoved(account, actorEmail);
        profilePictureRepository.deleteById(account.getId());
        accountRepository.delete(account);
        accountRepository.flush();
    }

    private Account findById(Long accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new IllegalStateException("The account could not be found."));
    }

    private void ensureAccountCanBeRemoved(Account account, String actorEmail) {
        if (account.getEmail().equalsIgnoreCase(actorEmail)) {
            throw new IllegalArgumentException("You cannot archive or delete your own account.");
        }
        if (account.getRole() == AccountRole.SUPERADMIN && accountRepository.countByRole(AccountRole.SUPERADMIN) <= 1) {
            throw new IllegalArgumentException("You cannot archive or delete the last system administrator.");
        }
    }

    @Transactional(readOnly = true)
    public List<RoleAuditLog> recentRoleChanges() {
        return roleAuditLogRepository.findTop20ByOrderByCreatedAtDesc();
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
            validatePassword(newPassword,
                    "Your new password must be at least 8 characters.",
                    "Your new password must use 72 UTF-8 bytes or fewer.");
            account.updatePassword(passwordEncoder.encode(newPassword));
        }
        account.updateProfile(form.getName().trim(), email);
        return accountRepository.saveAndFlush(account);
    }

    @Transactional
    public Account updateName(String currentEmail, AccountNameForm form) {
        Account account = findByEmail(currentEmail);
        if (!passwordEncoder.matches(form.getCurrentPassword(), account.getPasswordHash())) {
            throw new InvalidCurrentPasswordException();
        }
        account.updateName(form.getName().trim());
        return accountRepository.saveAndFlush(account);
    }

    private void validatePassword(String password, String minLengthMessage, String byteLimitMessage) {
        if (password == null) {
            return;
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(minLengthMessage);
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new IllegalArgumentException(byteLimitMessage);
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String cleanOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
