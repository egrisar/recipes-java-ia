package com.egrisar.recettes.account.job;

import java.time.Instant;

import com.egrisar.recettes.account.service.AccountService;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Purge quotidienne (03:00) des comptes dont le délai de suppression est échu.
 */
@Component
public class AccountPurgeJob {

    private final AccountService accounts;

    public AccountPurgeJob(AccountService accounts) {
        this.accounts = accounts;
    }

    @Scheduled(cron = "0 0 3 * * *")
    public void run() {
        accounts.purgeDueAccounts(Instant.now());
    }
}
