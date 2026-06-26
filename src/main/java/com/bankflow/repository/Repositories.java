package com.bankflow.repository;

import com.bankflow.entity.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// ── User Repository ───────────────────────────────────────────────────────

@Repository
interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByPhone(String phone);
}

// ── Account Repository ────────────────────────────────────────────────────

@Repository
interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByAccountNumber(String accountNumber);
    List<Account> findByUserId(Long userId);
    boolean existsByAccountNumber(String accountNumber);

    // ✅ Custom JPQL: find all SAVINGS accounts for interest calculation
    @Query("SELECT a FROM Account a WHERE a.accountType = 'SAVINGS' AND a.status = 'ACTIVE'")
    List<Account> findAllActiveSavingsAccounts();

    @Query("SELECT a FROM Account a WHERE a.accountType = 'CURRENT' AND a.status = 'ACTIVE'")
    List<Account> findAllActiveCurrentAccounts();
}

// ── Transaction Repository ────────────────────────────────────────────────

@Repository
interface TransactionRepository extends JpaRepository<Transaction, Long> {

    // Get last 10 transactions for mini statement
    @Query("""
        SELECT t FROM Transaction t
        WHERE t.fromAccount.id = :accountId OR t.toAccount.id = :accountId
        ORDER BY t.createdAt DESC
        LIMIT 10
        """)
    List<Transaction> findTop10ByAccountId(@Param("accountId") Long accountId);

    // Paginated full transaction history
    @Query("""
        SELECT t FROM Transaction t
        WHERE t.fromAccount.id = :accountId OR t.toAccount.id = :accountId
        ORDER BY t.createdAt DESC
        """)
    Page<Transaction> findAllByAccountId(@Param("accountId") Long accountId, Pageable pageable);

    Optional<Transaction> findByReferenceNumber(String referenceNumber);
}
