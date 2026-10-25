package com.resqpaw.web;

import com.resqpaw.account.AccountRole;
import com.resqpaw.account.AccountService;
import com.resqpaw.operations.IncidentStatus;
import com.resqpaw.operations.OperationsService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Arrays;

@Service
public class AdminDashboardService {

    private final AccountService accountService;
    private final OperationsService operationsService;
    private final JdbcTemplate jdbcTemplate;

    public AdminDashboardService(
            AccountService accountService, OperationsService operationsService, JdbcTemplate jdbcTemplate) {
        this.accountService = accountService;
        this.operationsService = operationsService;
        this.jdbcTemplate = jdbcTemplate;
    }

    public void populate(Model model) {
        YearMonth currentMonth = YearMonth.now();
        ZoneId zone = ZoneId.systemDefault();
        Instant monthStart = currentMonth.atDay(1).atStartOfDay(zone).toInstant();
        Instant previousMonthStart = currentMonth.minusMonths(1).atDay(1).atStartOfDay(zone).toInstant();
        model.addAttribute("roles", AccountRole.values());
        model.addAttribute("staffRoles", Arrays.stream(AccountRole.values())
                .filter(role -> role != AccountRole.USER)
                .toList());
        model.addAttribute("accounts", accountService.findAllAccounts());
        model.addAttribute("totalAccounts", accountService.countAccounts());
        model.addAttribute("userAccounts", accountService.countByRole(AccountRole.USER));
        model.addAttribute("responderAccounts", accountService.countByRole(AccountRole.RESPONDER));
        model.addAttribute("shelterAdminAccounts", accountService.countByRole(AccountRole.SHELTER_ADMIN));
        model.addAttribute("partnerAccounts", accountService.countByRole(AccountRole.PARTNER_ORG));
        model.addAttribute("superadminAccounts", accountService.countByRole(AccountRole.SUPERADMIN));
        model.addAttribute("pendingIncidents", operationsService.incidentCount(IncidentStatus.PENDING));
        model.addAttribute("resolvedIncidents", operationsService.incidentCount(IncidentStatus.RESOLVED));
        model.addAttribute("incidentsThisMonth", operationsService.incidentCountSince(monthStart));
        model.addAttribute("incidentsLastMonth",
                operationsService.incidentCountSince(previousMonthStart)
                        - operationsService.incidentCountSince(monthStart));
        model.addAttribute("shelterOccupancy", operationsService.shelterOccupancy());
        model.addAttribute("shelterCapacity", operationsService.shelterCapacity());
        model.addAttribute("adoptionApplications", operationsService.adoptionApplicationCount());
        model.addAttribute("averageDispatchMinutes", operationsService.averageDispatchResponseMinutes());
        model.addAttribute("roleChanges", accountService.recentRoleChanges());
        model.addAttribute("databaseIntegrity",
                jdbcTemplate.queryForObject("PRAGMA integrity_check", String.class));
    }
}
