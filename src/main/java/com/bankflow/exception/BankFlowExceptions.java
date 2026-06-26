package com.bankflow.exception;

// ── Custom Exceptions ──────────────────────────────────────────────────────

/**
 * Thrown when account has insufficient funds for a debit/transfer
 */
class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException(String message) {
        super(message);
    }
}

/**
 * Thrown when account/user/transaction is not found in DB
 */
class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}

/**
 * Thrown when account is FROZEN or CLOSED
 */
class AccountNotActiveException extends RuntimeException {
    public AccountNotActiveException(String message) {
        super(message);
    }
}

/**
 * Thrown when user tries duplicate registration or duplicate account number
 */
class DuplicateResourceException extends RuntimeException {
    public DuplicateResourceException(String message) {
        super(message);
    }
}

/**
 * Thrown when JWT token is invalid or expired
 */
class InvalidTokenException extends RuntimeException {
    public InvalidTokenException(String message) {
        super(message);
    }
}
