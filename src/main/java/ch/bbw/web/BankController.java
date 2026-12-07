package ch.bbw.web;

import ch.bbw.service.BankService;
import ch.bbw.web.dto.AccountResponse;
import ch.bbw.web.dto.BalanceResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/bank")
public class BankController {
    private final BankService bankService;

    public BankController(BankService bankService) {
        this.bankService = bankService;
    }

    @GetMapping("/balance")
    public BalanceResponse balance() {
        return new BalanceResponse(bankService.getBankBalance());
    }

    @GetMapping("/top5/highest")
    public List<AccountResponse> top5Highest() {
        return bankService.top5Highest().stream().map(AccountResponse::from).toList();
    }

    @GetMapping("/top5/lowest")
    public List<AccountResponse> top5Lowest() {
        return bankService.top5Lowest().stream().map(AccountResponse::from).toList();
    }
}