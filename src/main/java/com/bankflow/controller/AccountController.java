package com.bankflow.controller;

import com.bankflow.dto.BankFlowDTOs.*;
import com.bankflow.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * ✅ Account Controller — all endpoints require JWT (configured in SecurityConfig)
 * Clean controllers: no business logic, just delegate to service
 */
@RestController
@RequestMapping("/api/accounts")
@Tag(name = "Accounts", description = "Bank account and transaction operations")
@SecurityRequirement(name = "bearerAuth")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    // ── Account Management ────────────────────────────────────────────────

    @PostMapping
    @Operation(summary = "Open a new bank account (SAVINGS or CURRENT)")
    public ResponseEntity<AccountResponse> createAccount(@Valid @RequestBody CreateAccountRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(accountService.createAccount(request));
    }

    @GetMapping("/my")
    @Operation(summary = "Get all accounts of logged-in user")
    public ResponseEntity<List<AccountResponse>> getMyAccounts() {
        return ResponseEntity.ok(accountService.getMyAccounts());
    }

    // ── Transactions ──────────────────────────────────────────────────────

    @PostMapping("/transfer")
    @Operation(summary = "Transfer funds between accounts (ACID-compliant)")
    public ResponseEntity<TransactionResponse> transfer(@Valid @RequestBody TransferRequest request) {
        return ResponseEntity.ok(accountService.transfer(request));
    }

    @PostMapping("/deposit")
    @Operation(summary = "Deposit money into an account")
    public ResponseEntity<TransactionResponse> deposit(@Valid @RequestBody DepositRequest request) {
        return ResponseEntity.ok(accountService.deposit(request));
    }

    @PostMapping("/withdraw")
    @Operation(summary = "Withdraw money from an account")
    public ResponseEntity<TransactionResponse> withdraw(@Valid @RequestBody WithdrawRequest request) {
        return ResponseEntity.ok(accountService.withdraw(request));
    }

    // ── Transaction History ───────────────────────────────────────────────

    @GetMapping("/{accountNumber}/transactions")
    @Operation(summary = "Get paginated transaction history for an account")
    public ResponseEntity<Page<TransactionResponse>> getTransactionHistory(
        @PathVariable String accountNumber,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size) {

        return ResponseEntity.ok(accountService.getTransactionHistory(accountNumber, page, size));
    }

    @GetMapping("/{accountNumber}/mini-statement")
    @Operation(summary = "Get last 10 transactions (mini statement)")
    public ResponseEntity<List<TransactionResponse>> getMiniStatement(@PathVariable String accountNumber) {
        return ResponseEntity.ok(accountService.getMiniStatement(accountNumber));
    }
}
