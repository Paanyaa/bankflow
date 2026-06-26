package com.bankflow.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "users")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;       // e.g. rahul@bank.com

    @Column(nullable = false)
    private String password;       // BCrypt hashed

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false, unique = true)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;             // CUSTOMER, TELLER, ADMIN

    @Enumerated(EnumType.STRING)
    private KycStatus kycStatus;   // PENDING, VERIFIED, REJECTED

    @Column(updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL)
    private List<Account> accounts;

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
        if (this.kycStatus == null) this.kycStatus = KycStatus.PENDING;
    }

    public enum Role { CUSTOMER, TELLER, ADMIN }
    public enum KycStatus { PENDING, VERIFIED, REJECTED }
}
