package com.resqpaw.config;

import com.resqpaw.account.AccountRole;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/", "/login", "/register", "/css/**", "/images/**").permitAll()
                        .requestMatchers("/admin/**").hasRole(AccountRole.SUPERADMIN.name())
                        .requestMatchers("/user/**").hasRole(AccountRole.USER.name())
                        .requestMatchers("/responder/**").hasRole(AccountRole.RESPONDER.name())
                        .requestMatchers("/shelter/**").hasRole(AccountRole.SHELTER_ADMIN.name())
                        .requestMatchers("/partner/**").hasRole(AccountRole.PARTNER_ORG.name())
                        .requestMatchers("/account/**").authenticated()
                        .requestMatchers("/dashboard").authenticated()
                        .anyRequest().denyAll())
                .formLogin(form -> form
                        .loginPage("/login")
                        .usernameParameter("email")
                        .successHandler((request, response, authentication) -> {
                            AccountRole role = authentication.getAuthorities().stream()
                                    .map(authority -> authority.getAuthority())
                                    .map(authority -> authority.replaceFirst("^ROLE_", ""))
                                    .map(AccountRole::valueOf)
                                    .findFirst()
                                    .orElseThrow(() -> new IllegalStateException(
                                            "Authenticated account has no recognized role."));
                            String path = switch (role) {
                                case RESPONDER -> "/responder/dashboard";
                                case SHELTER_ADMIN -> "/shelter/dashboard";
                                case PARTNER_ORG -> "/partner/dashboard";
                                case SUPERADMIN -> "/admin/dashboard";
                                case USER -> "/user/dashboard";
                            };
                            response.sendRedirect(request.getContextPath() + path);
                        })
                        .failureUrl("/login?error")
                        .permitAll())
                .logout(logout -> logout
                        .logoutSuccessUrl("/?logout")
                        .permitAll())
                .build();
    }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
