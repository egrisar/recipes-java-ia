package com.egrisar.recettes.account.api;

import com.egrisar.recettes.account.api.AccountDtos.ProfileResponse;
import com.egrisar.recettes.account.service.AccountService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/profiles")
public class ProfileController {

    private final AccountService accounts;

    public ProfileController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/{pseudo}")
    public ProfileResponse publicProfile(@PathVariable String pseudo) {
        return accounts.publicProfile(pseudo);
    }
}
