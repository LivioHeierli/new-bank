package ch.bbw.service;

import ch.bbw.Bank;
import ch.bbw.Scheduled;
import ch.bbw.accounts.Account;
import ch.bbw.exceptions.InvalidAmountException;
import ch.bbw.exceptions.InvalidDateException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Dünne Service-Schicht zwischen den Controllern und der Bank.
 *
 * Die Methoden sind synchronized: Die Bank verwaltet ihre Konten in einer
 * TreeMap, die nicht thread-safe ist, HTTP-Requests laufen aber parallel.
 *
 * Über HTTP ist das Datum ein ISO-8601-Zeitstempel (oder fehlt). Erst hier
 * wird es in das Scheduled der Domäne umgerechnet, damit dessen interne
 * Darstellung nicht in der API sichtbar wird.
 */
@Service
public class BankService {
    private final Bank bank;

    public BankService(Bank bank) {
        this.bank = Objects.requireNonNull(bank, "bank");
    }

    public synchronized String createSavingsAccount() {
        return bank.createSavingsAccount();
    }

    public synchronized String createPromoYouthSavingsAccount() {
        return bank.createPromoYouthSavingsAccount();
    }

    public synchronized String createSalaryAccount(long creditLimit) {
        return bank.createSalaryAccount(creditLimit);
    }

    public synchronized Account getAccount(String id) throws InvalidAmountException {
        return bank.getAccount(id);
    }

    public synchronized long getBalance(String id) throws InvalidAmountException {
        return bank.getBalance(id);
    }

    public synchronized long getBankBalance() {
        return bank.getBalance();
    }

    /** date == null bedeutet "jetzt". Gibt den neuen Kontostand zurück. */
    public synchronized long deposit(String id, long amount, Instant date)
            throws InvalidAmountException, InvalidDateException {
        bank.deposit(id, toScheduled(date), amount);
        return bank.getBalance(id);
    }

    /** date == null bedeutet "jetzt". Gibt den neuen Kontostand zurück. */
    public synchronized long withdraw(String id, long amount, Instant date)
            throws InvalidAmountException, InvalidDateException {
        return bank.withdraw(id, toScheduled(date), amount);
    }

    public synchronized List<Account> top5Highest() {
        return bank.top5HighestBalances();
    }

    public synchronized List<Account> top5Lowest() {
        return bank.top5LowestBalances();
    }

    private static Scheduled toScheduled(Instant date) {
        if (date == null) {
            return Scheduled.now();
        }
        return new Scheduled(Duration.between(Instant.now(), date).toMillis());
    }
}