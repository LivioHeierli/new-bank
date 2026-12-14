package ch.bbw.web.dto;

import ch.bbw.accounts.Account;

/** Konto für die HTTP-Antwort. Beträge in Millirappen (100'000 = 1 CHF). */
public record AccountResponse(String id, String type, long balance) {

    public static AccountResponse from(Account account) {
        return new AccountResponse(account.getId(), account.getAccountType(), account.getBalance());
    }
}