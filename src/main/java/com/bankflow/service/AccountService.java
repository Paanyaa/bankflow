package com.bankflow.service;

import com.bankflow.dto.BankFlowDTOs.*;
import com.bankflow.entity.*;
import com.bankflow.exception.*;
import com.bankflow.repository.*;
import org.springframework.data.domain.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/**
 * ✅ AccountService handles:
 * - Creating bank accounts with unique account number generation
 * - Fund transfers with @Transactional (ACID guarantee)
 * - Deposit and withdrawal
 * - Transaction history (paginated)
 */
@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public AccountService(AccountRepository accountRepository,
                          TransactionRepository transactionRepository,
                          UserRepository userRepository) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    // ── Create Account ────────────────────────────────────────────────────

    @Transactional
    public AccountResponse createAccount(CreateAccountRequest request) {
        User currentUser = getCurrentUser();

        // Generate unique account number: BF + 10 digits
        String accountNumber = generateAccountNumber();

        Account account = Account.builder()
            .accountNumber(accountNumber)
            .accountType(request.accountType())
            .balance(request.initialDeposit())
            .user(currentUser)
            .build();

        Account saved = accountRepository.save(account);

        // Record the initial deposit as a transaction
        Transaction depositTxn = Transaction.builder()
            .toAccount(saved)
            .amount(request.initialDeposit())
            .type(Transaction.TransactionType.DEPOSIT)
            .description("Account opening deposit")
            .build();
        transactionRepository.save(depositTxn);

        return AccountResponse.from(saved);
    }

    // ── Fund Transfer ─────────────────────────────────────────────────────

    /**
     * ✅ @Transactional ensures: if ANYTHING fails between debit and credit,
     * the entire operation is ROLLED BACK. This is the ACID principle.
     * This is what separates banking apps from toy CRUD apps!
     */
    @Transactional
    public TransactionResponse transfer(TransferRequest request) {
        // 1. Load accounts
        Account from = findActiveAccount(request.fromAccountNumber());
        Account to   = findActiveAccount(request.toAccountNumber());

        // 2. Ownership check - ensure current user owns the source account
        User currentUser = getCurrentUser();
        if (!from.getUser().getId().equals(currentUser.getId())) {
            throw new AccountNotActiveException("You don't own this account");
        }

        // 3. Self-transfer check
        if (from.getAccountNumber().equals(to.getAccountNumber())) {
            throw new IllegalArgumentException("Cannot transfer to same account");
        }

        // 4. Debit and Credit (entity methods handle validation)
        from.debit(request.amount());   // throws InsufficientFundsException if balance low
        to.credit(request.amount());

        // 5. Save updated balances
        accountRepository.save(from);
        accountRepository.save(to);

        // 6. Record transaction
        Transaction txn = Transaction.builder()
            .fromAccount(from)
            .toAccount(to)
            .amount(request.amount())
            .type(Transaction.TransactionType.TRANSFER)
            .description(request.description() != null ? request.description() : "NEFT Transfer")
            .build();

        return TransactionResponse.from(transactionRepository.save(txn));
    }

    // ── Deposit ───────────────────────────────────────────────────────────

    @Transactional
    public TransactionResponse deposit(DepositRequest request) {
        Account account = findActiveAccount(request.accountNumber());
        account.credit(request.amount());
        accountRepository.save(account);

        Transaction txn = Transaction.builder()
            .toAccount(account)
            .amount(request.amount())
            .type(Transaction.TransactionType.DEPOSIT)
            .description(request.description() != null ? request.description() : "Cash Deposit")
            .build();

        return TransactionResponse.from(transactionRepository.save(txn));
    }

    // ── Withdraw ──────────────────────────────────────────────────────────

    @Transactional
    public TransactionResponse withdraw(WithdrawRequest request) {
        Account account = findActiveAccount(request.accountNumber());

        User currentUser = getCurrentUser();
        if (!account.getUser().getId().equals(currentUser.getId())) {
            throw new AccountNotActiveException("You don't own this account");
        }

        account.debit(request.amount());
        accountRepository.save(account);

        Transaction txn = Transaction.builder()
            .fromAccount(account)
            .amount(request.amount())
            .type(Transaction.TransactionType.WITHDRAWAL)
            .description("Cash Withdrawal")
            .build();

        return TransactionResponse.from(transactionRepository.save(txn));
    }

    // ── Get Accounts ──────────────────────────────────────────────────────

    public List<AccountResponse> getMyAccounts() {
        User currentUser = getCurrentUser();
        return accountRepository.findByUserId(currentUser.getId())
            .stream()
            .map(AccountResponse::from)
            .collect(Collectors.toList());
    }

    // ── Transaction History (Paginated) ───────────────────────────────────

    public Page<TransactionResponse> getTransactionHistory(String accountNumber, int page, int size) {
        Account account = findActiveAccount(accountNumber);
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return transactionRepository.findAllByAccountId(account.getId(), pageable)
            .map(TransactionResponse::from);
    }

    // ── Mini Statement (last 10) ──────────────────────────────────────────

    public List<TransactionResponse> getMiniStatement(String accountNumber) {
        Account account = findActiveAccount(accountNumber);
        return transactionRepository.findTop10ByAccountId(account.getId())
            .stream()
            .map(TransactionResponse::from)
            .collect(Collectors.toList());
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private Account findActiveAccount(String accountNumber) {
        Account account = accountRepository.findByAccountNumber(accountNumber)
            .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + accountNumber));

        if (account.getStatus() != Account.AccountStatus.ACTIVE) {
            throw new AccountNotActiveException("Account " + accountNumber + " is " + account.getStatus());
        }
        return account;
    }

    private User getCurrentUser() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByUsername(username)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private String generateAccountNumber() {
        String accountNumber;
        do {
            long number = (long) (Math.random() * 9_000_000_000L) + 1_000_000_000L;
            accountNumber = "BF" + number;
        } while (accountRepository.existsByAccountNumber(accountNumber));
        return accountNumber;
    }
}
