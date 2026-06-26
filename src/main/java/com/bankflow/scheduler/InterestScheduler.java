package com.bankflow.scheduler;

import com.bankflow.entity.*;
import com.bankflow.repository.*;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * ✅ Interest Scheduler:
 * - Uses Spring's @Scheduled with cron expression
 * - Runs at midnight every day (0 0 0 * * *)
 * - Calculates daily interest = (annual rate / 365) × balance
 * - Credits interest to all active SAVINGS and CURRENT accounts
 *
 * This is a RESUME HIGHLIGHT — very few freshers implement scheduled jobs!
 */
@Component
public class InterestScheduler {

    private static final Logger log = LoggerFactory.getLogger(InterestScheduler.class);

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    @Value("${app.interest.rate.savings:0.04}")  // 4% annual default
    private double savingsInterestRate;

    @Value("${app.interest.rate.current:0.02}")  // 2% annual default
    private double currentInterestRate;

    public InterestScheduler(AccountRepository accountRepository,
                             TransactionRepository transactionRepository) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
    }

    /**
     * Cron: "0 0 0 * * *" = At 00:00:00 every day
     * To test: change to "0 * * * * *" (every minute)
     */
    @Scheduled(cron = "0 0 0 * * *")
    @Transactional
    public void creditDailyInterest() {
        log.info("⏰ Interest scheduler started...");

        int processed = 0;

        // Process SAVINGS accounts
        List<Account> savingsAccounts = accountRepository.findAllActiveSavingsAccounts();
        for (Account account : savingsAccounts) {
            BigDecimal interest = calculateDailyInterest(account.getBalance(), savingsInterestRate);
            if (interest.compareTo(BigDecimal.ZERO) > 0) {
                account.credit(interest);
                accountRepository.save(account);
                recordInterestTransaction(account, interest);
                processed++;
            }
        }

        // Process CURRENT accounts
        List<Account> currentAccounts = accountRepository.findAllActiveCurrentAccounts();
        for (Account account : currentAccounts) {
            BigDecimal interest = calculateDailyInterest(account.getBalance(), currentInterestRate);
            if (interest.compareTo(BigDecimal.ZERO) > 0) {
                account.credit(interest);
                accountRepository.save(account);
                recordInterestTransaction(account, interest);
                processed++;
            }
        }

        log.info("✅ Interest credited to {} accounts", processed);
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    /**
     * Daily interest = (Annual Rate / 365) × Balance
     * E.g. ₹10,000 × (4% / 365) = ₹1.10 per day
     */
    private BigDecimal calculateDailyInterest(BigDecimal balance, double annualRate) {
        BigDecimal dailyRate = BigDecimal.valueOf(annualRate / 365);
        return balance.multiply(dailyRate).setScale(2, RoundingMode.HALF_UP);
    }

    private void recordInterestTransaction(Account account, BigDecimal interest) {
        Transaction txn = Transaction.builder()
            .toAccount(account)
            .amount(interest)
            .type(Transaction.TransactionType.INTEREST)
            .description("Daily interest credit @ " +
                (account.getAccountType() == Account.AccountType.SAVINGS
                    ? savingsInterestRate * 100 : currentInterestRate * 100) + "% p.a.")
            .build();
        transactionRepository.save(txn);
    }
}
