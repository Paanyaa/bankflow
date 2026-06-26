package com.bankflow.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String referenceNumber;  // Unique txn ref e.g. TXN20240101123456

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "from_account_id")
    private Account fromAccount;     // null for deposits

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "to_account_id")
    private Account toAccount;       // null for withdrawals

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionType type;    // DEPOSIT, WITHDRAWAL, TRANSFER, INTEREST

    @Enumerated(EnumType.STRING)
    private TransactionStatus status; // SUCCESS, FAILED

    private String description;       // e.g. "NEFT Transfer", "Monthly Interest"

    @Column(updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
        if (this.status == null) this.status = TransactionStatus.SUCCESS;
        // Auto-generate reference number
        if (this.referenceNumber == null) {
            this.referenceNumber = "TXN" + System.currentTimeMillis();
        }
    }

    public enum TransactionType { DEPOSIT, WITHDRAWAL, TRANSFER, INTEREST }
    public enum TransactionStatus { SUCCESS, FAILED }
}
