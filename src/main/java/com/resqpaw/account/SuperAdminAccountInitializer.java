package com.resqpaw.account;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;

@Component
public class SuperAdminAccountInitializer implements ApplicationRunner {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public SuperAdminAccountInitializer(
            AccountRepository accountRepository,
            PasswordEncoder passwordEncoder,
            @Value("${SUPERADMIN_EMAIL:}") String email,
            @Value("${SUPERADMIN_PASSWORD:}") String password) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        boolean hasEmail = email != null && !email.isBlank();
        boolean hasPassword = password != null && !password.isBlank();
        if (!hasEmail && !hasPassword) {
            return;
        }
        if (!hasEmail || !hasPassword) {
            throw new IllegalStateException(
                    "Set both SUPERADMIN_EMAIL and SUPERADMIN_PASSWORD to create the superadmin account.");
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (normalizedEmail.length() > 254 || !EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
            throw new IllegalStateException("SUPERADMIN_EMAIL must be a valid email address of at most 254 characters.");
        }
        int passwordBytes = password.getBytes(StandardCharsets.UTF_8).length;
        if (password.length() < 12 || passwordBytes > 72) {
            throw new IllegalStateException(
                    "SUPERADMIN_PASSWORD must be at least 12 characters and no more than 72 UTF-8 bytes.");
        }

        accountRepository.findByEmail(normalizedEmail).ifPresentOrElse(account -> {
            if (account.getRole() != AccountRole.SUPERADMIN) {
                throw new IllegalStateException(
                        "The configured superadmin email already belongs to a USER account; it was not promoted.");
            }
        }, () -> accountRepository.saveAndFlush(new Account(
                "Super Administrator",
                normalizedEmail,
                passwordEncoder.encode(password),
                AccountRole.SUPERADMIN)));
    }
}
