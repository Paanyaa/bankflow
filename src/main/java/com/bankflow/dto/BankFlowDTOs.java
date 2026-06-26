package com.bankflow.dto;

import com.bankflow.entity.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTOs (Data Transfer Objects) — Never expose entities directly to API!
 * Requests come in as DTOs → Service converts to Entity → Response DTO goes out.
 */
public class BankFlowDTOs {

    // ═══════════════════════════════════════════
    // REQUEST DTOs (what client sends to API)
    // ═══════════════════════════════════════════

    public record RegisterRequest(
        @NotBlank(message = "Username is required")
        @Email(message = "Username must be a valid email")
        String username,

        @NotBlank(message = "Password is required")
        @Size(min = 8, message = "Password must be at least 8 characters")
        String password,

        @NotBlank(message = "Full name is required")
        String fullName,

        @NotBlank(message = "Phone is required")
        @Pattern(regexp = "^[6-9]\\d{9}$", message = "Enter valid 10-digit Indian mobile number")
        String phone
    ) {}

    public record LoginRequest(
        @NotBlank String username,
        @NotBlank String password
    ) {}

    public record CreateAccountRequest(
        @NotNull(message = "Account type is required")
        Account.AccountType accountType,   // SAVINGS or CURRENT

        @DecimalMin(value = "500.0", message = "Minimum opening balance is ₹500")
        BigDecimal initialDeposit
    ) {}

    public record TransferRequest(
        @NotBlank(message = "From account number is required")
        String fromAccountNumber,

        @NotBlank(message = "To account number is required")
        String toAccountNumber,

        @NotNull @DecimalMin(value = "1.0", message = "Minimum transfer amount is ₹1")
        BigDecimal amount,

        String description    // Optional note e.g. "Rent payment"
    ) {}

    public record DepositRequest(
        @NotBlank String accountNumber,
        @NotNull @DecimalMin("1.0") BigDecimal amount,
        String description
    ) {}

    public record WithdrawRequest(
        @NotBlank String accountNumber,
        @NotNull @DecimalMin("1.0") BigDecimal amount
    ) {}

    // ═══════════════════════════════════════════
    // RESPONSE DTOs (what API sends to client)
    // ═══════════════════════════════════════════

    public record AuthResponse(
        String token,
        String tokenType,
        String username,
        String role
    ) {
        public static AuthResponse of(String token, User user) {
            return new AuthResponse(token, "Bearer", user.getUsername(), user.getRole().name());
        }
    }

    public record AccountResponse(
        Long id,
        String accountNumber,
        String accountType,
        BigDecimal balance,
        String status,
        String ownerName,
        LocalDateTime createdAt
    ) {
        public static AccountResponse from(Account a) {
            return new AccountResponse(
                a.getId(),
                a.getAccountNumber(),
                a.getAccountType().name(),
                a.getBalance(),
                a.getStatus().name(),
                a.getUser().getFullName(),
                a.getCreatedAt()
            );
        }
    }

    public record TransactionResponse(
        Long id,
        String referenceNumber,
        String type,
        BigDecimal amount,
        String fromAccount,
        String toAccount,
        String description,
        String status,
        LocalDateTime createdAt
    ) {
        public static TransactionResponse from(Transaction t) {
            return new TransactionResponse(
                t.getId(),
                t.getReferenceNumber(),
                t.getType().name(),
                t.getAmount(),
                t.getFromAccount() != null ? t.getFromAccount().getAccountNumber() : null,
                t.getToAccount() != null ? t.getToAccount().getAccountNumber() : null,
                t.getDescription(),
                t.getStatus().name(),
                t.getCreatedAt()
            );
        }
    }

    public record ApiResponse(String message, Object data) {
        public static ApiResponse success(String message) {
            return new ApiResponse(message, null);
        }
        public static ApiResponse success(String message, Object data) {
            return new ApiResponse(message, data);
        }
    }
}
