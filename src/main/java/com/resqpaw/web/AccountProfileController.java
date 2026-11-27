package com.resqpaw.web;

import com.resqpaw.account.Account;
import com.resqpaw.account.AccountNameForm;
import com.resqpaw.account.AccountService;
import com.resqpaw.account.InvalidCurrentPasswordException;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AccountProfileController {

    private final AccountService accountService;

    public AccountProfileController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/account/profile")
    public String profile(
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {
        Account account = accountService.findByEmail(userDetails.getUsername());
        return renderProfile(account, nameForm(account), model);
    }

    @PostMapping("/account/profile")
    public String updateName(
            @Valid @ModelAttribute("accountNameForm") AccountNameForm form,
            BindingResult bindingResult,
            @AuthenticationPrincipal UserDetails userDetails,
            Model model,
            RedirectAttributes redirectAttributes) {
        Account account = accountService.findByEmail(userDetails.getUsername());
        if (bindingResult.hasErrors()) {
            return renderProfile(account, form, model);
        }

        try {
            accountService.updateName(userDetails.getUsername(), form);
            redirectAttributes.addFlashAttribute("successMessage", "Your name was updated.");
            return "redirect:/account/profile";
        } catch (InvalidCurrentPasswordException exception) {
            bindingResult.rejectValue("currentPassword", "invalid",
                    "Your current password is incorrect.");
            return renderProfile(account, form, model);
        }
    }

    private String renderProfile(Account account, AccountNameForm form, Model model) {
        model.addAttribute("currentAccount", account);
        model.addAttribute("accountNameForm", form);
        return "account-profile";
    }

    private AccountNameForm nameForm(Account account) {
        AccountNameForm form = new AccountNameForm();
        form.setName(account.getName());
        return form;
    }
}
