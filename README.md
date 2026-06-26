# 🏦 BankFlow — Core Banking System

> A production-grade Core Banking REST API built with Spring Boot 3, Spring Security (JWT), and MySQL.
> Designed as a **resume-level project** for Java/Spring Developer roles in BFSI (Banking, Financial Services, Insurance).

---

## 📋 Table of Contents
1. [Tech Stack](#tech-stack)
2. [Architecture](#architecture)
3. [Step-by-Step Setup Guide](#setup-guide)
4. [How to Develop: Module by Module](#how-to-develop)
5. [API Reference](#api-reference)
6. [Key Concepts to Explain in Interviews](#interview-concepts)

---

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Framework | Spring Boot 3.2 |
| Security | Spring Security + JWT (jjwt) |
| Database | MySQL 8 + Spring Data JPA |
| ORM | Hibernate |
| Scheduler | Spring @Scheduled |
| Validation | Jakarta Validation |
| Docs | Swagger / OpenAPI 3 |
| Testing | JUnit 5 + Mockito |
| Build | Maven |

---

## Architecture

```
Client (Postman/Frontend)
        │
        ▼
   [JWT Filter]          ← Validates Bearer token on every request
        │
        ▼
  [Controller]           ← Receives request, calls service
        │
        ▼
   [Service]             ← Business logic, @Transactional
        │
   ┌────┴────┐
   ▼         ▼
[Repository] [Scheduler] ← JPA repos + cron jobs
   │
   ▼
 [MySQL]
```

### Package Structure
```
com.bankflow/
├── BankFlowApplication.java       ← Entry point
├── controller/
│   ├── AuthController.java        ← /api/auth/**
│   └── AccountController.java     ← /api/accounts/**
├── service/
│   ├── AuthService.java           ← Register, Login, UserDetailsService
│   └── AccountService.java        ← Transfer, Deposit, Withdraw
├── repository/
│   └── Repositories.java          ← UserRepo, AccountRepo, TransactionRepo
├── entity/
│   ├── User.java                  ← Bank customer/admin
│   ├── Account.java               ← SAVINGS / CURRENT account
│   └── Transaction.java           ← Every debit/credit record
├── dto/
│   └── BankFlowDTOs.java          ← Request/Response records
├── security/
│   ├── JwtUtils.java              ← Token generation & validation
│   └── JwtAuthFilter.java         ← Per-request JWT check
├── scheduler/
│   └── InterestScheduler.java     ← Daily interest cron job
├── exception/
│   ├── BankFlowExceptions.java    ← Custom exception classes
│   └── GlobalExceptionHandler.java← @RestControllerAdvice
└── config/
    └── SecurityConfig.java        ← Spring Security configuration
```

---

## Setup Guide

### Prerequisites
- Java 17+
- Maven 3.8+
- MySQL 8.0+
- IDE: IntelliJ IDEA (recommended) or Eclipse

### Step 1: Clone and Open Project
```bash
# Open the bankflow/ folder in IntelliJ IDEA
# IntelliJ will auto-detect it as a Maven project
```

### Step 2: Create MySQL Database
```sql
-- Open MySQL Workbench or terminal
CREATE DATABASE bankflow_db;
-- The tables will be auto-created by Hibernate (spring.jpa.hibernate.ddl-auto=update)
```

### Step 3: Update application.properties
```properties
# Edit src/main/resources/application.properties
spring.datasource.username=root          # Your MySQL username
spring.datasource.password=your_password # Your MySQL password
```

### Step 4: Run the Application
```bash
# In IntelliJ: Right-click BankFlowApplication.java → Run
# OR in terminal:
mvn spring-boot:run
```

### Step 5: Test with Swagger
Open: http://localhost:8080/swagger-ui.html

---

## How to Develop: Module by Module

### 🔴 Module 1: Entities (Start Here!)
**Files:** `User.java`, `Account.java`, `Transaction.java`

These are your database tables. Learn:
- `@Entity`, `@Table` → marks class as a DB table
- `@Id`, `@GeneratedValue` → primary key auto-increment
- `@Column(nullable = false, unique = true)` → DB constraints
- `@ManyToOne`, `@OneToMany` → relationships (foreign keys)
- `@PrePersist` → runs before INSERT (like a trigger)
- `@Enumerated(EnumType.STRING)` → stores enum as text in DB

```java
// Try running the app after creating entities.
// Check MySQL — tables should be auto-created by Hibernate!
```

### 🟡 Module 2: Repositories
**File:** `Repositories.java`

Learn:
- Extend `JpaRepository<Entity, IdType>` → get free CRUD methods
- Spring Data query methods: `findByAccountNumber()` — Spring auto-generates SQL!
- `@Query` with JPQL for custom queries
- `Page<T>` and `Pageable` for pagination

```java
// Test: Open MySQL and check if a findBy method generates correct SQL
// Set spring.jpa.show-sql=true to see the generated SQL
```

### 🟢 Module 3: Service Layer (Core Logic)
**Files:** `AccountService.java`, `AuthService.java`

This is where banking logic lives. Key concepts:

**`@Transactional` — Most Important!**
```java
@Transactional
public void transfer(TransferRequest req) {
    from.debit(amount);   // Step 1
    to.credit(amount);    // Step 2
    // If Step 2 throws ANY exception,
    // Step 1 is automatically ROLLED BACK!
    // Money never disappears!
}
```

**BCrypt Password Hashing:**
```java
passwordEncoder.encode("mypassword")
// Stores: "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy"
// NEVER store plain text passwords!
```

### 🔵 Module 4: Security (JWT)
**Files:** `JwtUtils.java`, `JwtAuthFilter.java`, `SecurityConfig.java`

How JWT flow works:
```
1. User logs in with username + password
2. Server validates credentials
3. Server generates JWT token (signed with secret key)
4. Client stores token and sends it in every request header:
   Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
5. JwtAuthFilter reads token, validates it, sets user in SecurityContext
6. Controller can access current user via SecurityContextHolder
```

### 🟣 Module 5: Controllers
**Files:** `AuthController.java`, `AccountController.java`

Controllers should be THIN — just receive request, call service, return response.
```java
// BAD ❌ — business logic in controller
@PostMapping("/transfer")
public ResponseEntity<?> transfer(...) {
    if (balance < amount) throw ...  // DON'T!
    account.balance -= amount;       // DON'T!
}

// GOOD ✅ — delegate to service
@PostMapping("/transfer")
public ResponseEntity<TransactionResponse> transfer(...) {
    return ResponseEntity.ok(accountService.transfer(request));
}
```

### ⚫ Module 6: Tests
**File:** `AccountServiceTest.java`

Write at least these 5 tests:
1. Successful transfer updates both balances ✅
2. Insufficient funds throws exception ✅
3. Transfer to same account rejected ✅
4. Deposit increases balance ✅
5. Frozen account transfer rejected ✅

Run tests: `mvn test` or click the green play button in IntelliJ

---

## API Reference

### Authentication
```
POST /api/auth/register    → Register new customer
POST /api/auth/login       → Login, get JWT token
```

### Accounts (require JWT in header)
```
POST   /api/accounts                           → Open new account
GET    /api/accounts/my                        → Get my accounts
POST   /api/accounts/transfer                  → Transfer funds
POST   /api/accounts/deposit                   → Deposit money
POST   /api/accounts/withdraw                  → Withdraw money
GET    /api/accounts/{accNo}/transactions      → Full history (paginated)
GET    /api/accounts/{accNo}/mini-statement    → Last 10 transactions
```

### Sample Request: Register
```json
POST /api/auth/register
{
  "username": "rahul@gmail.com",
  "password": "Test1234!",
  "fullName": "Rahul Sharma",
  "phone": "9876543210"
}
```

### Sample Request: Transfer
```
Headers: Authorization: Bearer <your-jwt-token>

POST /api/accounts/transfer
{
  "fromAccountNumber": "BF1234567890",
  "toAccountNumber":   "BF9876543210",
  "amount": 5000.00,
  "description": "Rent payment"
}
```

---

## Interview Concepts

### Q: Why @Transactional on transfer?
> "In a fund transfer, we debit the sender AND credit the receiver. If the credit fails midway, the debit must be rolled back — otherwise money disappears. `@Transactional` wraps both operations in a single ACID database transaction. Either both succeed, or neither does."

### Q: Why JWT over sessions?
> "REST APIs are stateless — the server doesn't store session state. JWT embeds the user's identity in a signed token. The server only needs the secret key to verify it, making it horizontally scalable — any server in a cluster can validate any token."

### Q: What is BCrypt?
> "BCrypt is a one-way hashing algorithm with a built-in salt and configurable cost factor. Even if the database is breached, attackers can't reverse the hash to get the original password."

### Q: Explain @RestControllerAdvice
> "It's a global exception handler. Instead of writing try-catch in every controller method, I throw custom exceptions from the service layer and @RestControllerAdvice catches them centrally and converts them to proper HTTP responses with correct status codes."

---

## Resume Bullet Points (Copy These!)

- *Built a Core Banking REST API with Spring Boot 3 implementing ACID-compliant fund transfers using `@Transactional`*
- *Implemented JWT-based authentication with role-based access control (CUSTOMER/TELLER/ADMIN) using Spring Security*
- *Designed paginated transaction history with Spring Data JPA custom JPQL queries*
- *Implemented scheduled daily interest calculation using Spring `@Scheduled` cron jobs*
- *Wrote unit tests with JUnit 5 and Mockito covering 5+ critical banking scenarios*
- *Documented all REST endpoints with Swagger/OpenAPI 3*
