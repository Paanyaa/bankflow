package com.bankflow.service;

import com.bankflow.dto.BankFlowDTOs.*;
import com.bankflow.entity.*;
import com.bankflow.exception.*;
import com.bankflow.repository.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * ✅ Unit Tests with Mockito
 * - @ExtendWith(MockitoExtension.class) → enables Mockito annotations
 * - @Mock → creates mock objects (fake DB, fake security context)
 * - @InjectMocks → injects mocks into the real service
 * - No Spring context needed → tests run FAST
 */
@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock private AccountRepository accountRepository;
    @Mock private TransactionRepository transactionRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks
    private AccountService accountService;

    private User testUser;
    private Account savingsAccount;
    private Account targetAccount;

    @BeforeEach
    void setUp() {
        // Create test user
        testUser = User.builder()
            .id(1L)
            .username("test@bank.com")
            .fullName("Test User")
            .role(User.Role.CUSTOMER)
            .build();

        // Create a SAVINGS account with ₹5000 balance
        savingsAccount = Account.builder()
            .id(1L)
            .accountNumber("BF1234567890")
            .accountType(Account.AccountType.SAVINGS)
            .balance(new BigDecimal("5000.00"))
            .status(Account.AccountStatus.ACTIVE)
            .user(testUser)
            .build();

        // Create a target account for transfers
        User otherUser = User.builder().id(2L).fullName("Other User").build();
        targetAccount = Account.builder()
            .id(2L)
            .accountNumber("BF9876543210")
            .accountType(Account.AccountType.SAVINGS)
            .balance(new BigDecimal("1000.00"))
            .status(Account.AccountStatus.ACTIVE)
            .user(otherUser)
            .build();

        // Mock Spring Security context
        mockSecurityContext("test@bank.com");
    }

    // ── Transfer Tests ────────────────────────────────────────────────────

    @Test
    @DisplayName("✅ Successful fund transfer debits sender and credits receiver")
    void transfer_ShouldDebitSenderAndCreditReceiver() {
        // Arrange
        TransferRequest request = new TransferRequest(
            "BF1234567890", "BF9876543210", new BigDecimal("1000.00"), "Test transfer"
        );

        when(accountRepository.findByAccountNumber("BF1234567890")).thenReturn(Optional.of(savingsAccount));
        when(accountRepository.findByAccountNumber("BF9876543210")).thenReturn(Optional.of(targetAccount));
        when(userRepository.findByUsername("test@bank.com")).thenReturn(Optional.of(testUser));
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Act
        TransactionResponse response = accountService.transfer(request);

        // Assert
        assertThat(savingsAccount.getBalance()).isEqualByComparingTo("4000.00"); // 5000 - 1000
        assertThat(targetAccount.getBalance()).isEqualByComparingTo("2000.00");  // 1000 + 1000
        assertThat(response.type()).isEqualTo("TRANSFER");

        // Verify save was called for both accounts
        verify(accountRepository, times(2)).save(any(Account.class));
    }

    @Test
    @DisplayName("❌ Transfer with insufficient funds throws InsufficientFundsException")
    void transfer_WithInsufficientFunds_ShouldThrowException() {
        // Arrange — try to transfer more than balance
        TransferRequest request = new TransferRequest(
            "BF1234567890", "BF9876543210", new BigDecimal("9999.00"), "Too much"
        );

        when(accountRepository.findByAccountNumber("BF1234567890")).thenReturn(Optional.of(savingsAccount));
        when(accountRepository.findByAccountNumber("BF9876543210")).thenReturn(Optional.of(targetAccount));
        when(userRepository.findByUsername("test@bank.com")).thenReturn(Optional.of(testUser));

        // Act + Assert
        assertThatThrownBy(() -> accountService.transfer(request))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("Insufficient balance");

        // Verify NO save happened (transaction was rolled back)
        verify(accountRepository, never()).save(any());
    }

    @Test
    @DisplayName("❌ Transfer to same account is rejected")
    void transfer_ToSameAccount_ShouldThrowException() {
        TransferRequest request = new TransferRequest(
            "BF1234567890", "BF1234567890", new BigDecimal("100.00"), "Self transfer"
        );

        when(accountRepository.findByAccountNumber("BF1234567890")).thenReturn(Optional.of(savingsAccount));
        when(userRepository.findByUsername("test@bank.com")).thenReturn(Optional.of(testUser));

        assertThatThrownBy(() -> accountService.transfer(request))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("same account");
    }

    // ── Deposit Tests ─────────────────────────────────────────────────────

    @Test
    @DisplayName("✅ Deposit correctly increases account balance")
    void deposit_ShouldIncreaseBalance() {
        DepositRequest request = new DepositRequest("BF1234567890", new BigDecimal("2000.00"), "Cash");

        when(accountRepository.findByAccountNumber("BF1234567890")).thenReturn(Optional.of(savingsAccount));
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        accountService.deposit(request);

        assertThat(savingsAccount.getBalance()).isEqualByComparingTo("7000.00"); // 5000 + 2000
    }

    @Test
    @DisplayName("❌ Deposit to non-existent account throws ResourceNotFoundException")
    void deposit_ToNonExistentAccount_ShouldThrowException() {
        DepositRequest request = new DepositRequest("BF0000000000", new BigDecimal("100.00"), null);

        when(accountRepository.findByAccountNumber("BF0000000000")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.deposit(request))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── Frozen Account Test ───────────────────────────────────────────────

    @Test
    @DisplayName("❌ Transfer from frozen account is rejected")
    void transfer_FromFrozenAccount_ShouldThrowException() {
        savingsAccount.setStatus(Account.AccountStatus.FROZEN);

        TransferRequest request = new TransferRequest(
            "BF1234567890", "BF9876543210", new BigDecimal("100.00"), "Test"
        );

        when(accountRepository.findByAccountNumber("BF1234567890")).thenReturn(Optional.of(savingsAccount));
        when(userRepository.findByUsername("test@bank.com")).thenReturn(Optional.of(testUser));

        assertThatThrownBy(() -> accountService.transfer(request))
            .isInstanceOf(AccountNotActiveException.class)
            .hasMessageContaining("FROZEN");
    }

    // ── Helper ────────────────────────────────────────────────────────────

    private void mockSecurityContext(String username) {
        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn(username);
        SecurityContext securityContext = mock(SecurityContext.class);
        when(securityContext.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(securityContext);
    }
}
