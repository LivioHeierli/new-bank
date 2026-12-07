package ch.bbw.web;

import ch.bbw.exceptions.InvalidAmountException;
import ch.bbw.exceptions.InvalidDateException;
import ch.bbw.service.BankService;
import ch.bbw.web.dto.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/accounts")
public class AccountController {
    private final BankService bankService;

    public AccountController(BankService bankService) {
        this.bankService = bankService;
    }

    @PostMapping("/savings")
    public ResponseEntity<AccountIdResponse> createSavings() {
        return created(bankService.createSavingsAccount());
    }

    @PostMapping("/promo-youth")
    public ResponseEntity<AccountIdResponse> createPromoYouth() {
        return created(bankService.createPromoYouthSavingsAccount());
    }

    @PostMapping("/salary")
    public ResponseEntity<AccountIdResponse> createSalary(@RequestBody CreateSalaryAccountRequest request) {
        return created(bankService.createSalaryAccount(request.creditLimit()));
    }

    @GetMapping("/{id}")
    public AccountResponse get(@PathVariable String id) throws InvalidAmountException {
        return AccountResponse.from(bankService.getAccount(id));
    }

    @GetMapping("/{id}/balance")
    public BalanceResponse balance(@PathVariable String id) throws InvalidAmountException {
        return new BalanceResponse(bankService.getBalance(id));
    }

    @PostMapping("/{id}/deposit")
    public BalanceResponse deposit(@PathVariable String id, @RequestBody DepositRequest request)
            throws InvalidAmountException, InvalidDateException {
        return new BalanceResponse(bankService.deposit(id, request.amount(), request.date()));
    }

    @PostMapping("/{id}/withdraw")
    public BalanceResponse withdraw(@PathVariable String id, @RequestBody WithdrawRequest request)
            throws InvalidAmountException, InvalidDateException {
        return new BalanceResponse(bankService.withdraw(id, request.amount(), request.date()));
    }

    /** Stretch goal: Buchungshistorie. */
    @GetMapping("/{id}/bookings")
    public List<BookingResponse> bookings(@PathVariable String id) throws InvalidAmountException {
        return bankService.getAccount(id).getBookings().stream()
                .map(BookingResponse::from)
                .toList();
    }

    private static ResponseEntity<AccountIdResponse> created(String id) {
        return ResponseEntity.created(URI.create("/accounts/" + id)).body(new AccountIdResponse(id));
    }
}