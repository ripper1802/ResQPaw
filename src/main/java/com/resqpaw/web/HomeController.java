package com.resqpaw.web;

import com.resqpaw.account.Account;
import com.resqpaw.account.AccountRegistrationForm;
import com.resqpaw.account.AccountService;
import com.resqpaw.account.DuplicateEmailException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.nio.charset.StandardCharsets;

@Controller
public class HomeController {

    private final AccountService accountService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    public HomeController(
            AccountService accountService,
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository) {
        this.accountService = accountService;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
    }

    @GetMapping("/")
    public String home(
            Authentication authentication,
            Model model,
            HttpServletRequest request,
            HttpServletResponse response) {
        boolean isAuthenticated = authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
        model.addAttribute("isAuthenticated", isAuthenticated);
        if (isAuthenticated) {
            model.addAttribute("currentAccount", accountService.findByEmail(authentication.getName()));
            securityContextRepository.saveContext(SecurityContextHolder.getContext(), request, response);
        }
        return "index";
    }

    @GetMapping("/register")
    public String register(Model model) {
        model.addAttribute("registrationForm", new AccountRegistrationForm());
        return "register";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @PostMapping("/register")
    public String createAccount(
            @Valid @ModelAttribute("registrationForm") AccountRegistrationForm form,
            BindingResult bindingResult,
            HttpServletRequest request,
            HttpServletResponse response) {
        if (bindingResult.hasErrors()) {
            return "register";
        }
        if (form.getPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            bindingResult.rejectValue("password", "size", "Your password must use 72 UTF-8 bytes or fewer.");
            return "register";
        }

        try {
            Account account = accountService.createAccount(form);
            Authentication authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(
                            account.getEmail(), form.getPassword()));
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);
            request.getSession(true);
            request.changeSessionId();
            securityContextRepository.saveContext(context, request, response);
            return "redirect:/user/dashboard";
        } catch (DuplicateEmailException exception) {
            bindingResult.rejectValue("email", "duplicate", "An account with this email already exists.");
            return "register";
        }
    }
}
