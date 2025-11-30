package apap.ti._5.flight_2306165755_be.restservice;

import apap.ti._5.flight_2306165755_be.model.PaymentMethod;
import apap.ti._5.flight_2306165755_be.model.TopUpTransaction;
import apap.ti._5.flight_2306165755_be.model.TopUpTransaction.TransactionStatus;
import apap.ti._5.flight_2306165755_be.repository.PaymentMethodRepository;
import apap.ti._5.flight_2306165755_be.repository.TopUpTransactionRepository;
import apap.ti._5.flight_2306165755_be.restdto.request.topup.CreateTopUp;
import apap.ti._5.flight_2306165755_be.restdto.request.topup.UpdateTopUp;
import apap.ti._5.flight_2306165755_be.restdto.response.TopUpResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.UserTopUpResponse;
import apap.ti._5.flight_2306165755_be.security.jwt.JwtUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class TopUpServiceTest {

    @Mock private TopUpTransactionRepository transactionRepository;
    @Mock private PaymentMethodRepository paymentMethodRepository;
    @Mock private JwtUtils jwtUtils;
    @Mock private RoleService roleService;
    @Mock private ExternalApiService externalApiService;

    @InjectMocks @Spy
    private TopUpService topUpService;

    private final UUID ADMIN_ID = UUID.randomUUID();
    private final UUID CUSTOMER_ID = UUID.randomUUID();
    private final UUID TRANSACTION_ID = UUID.randomUUID();
    private final UUID PAYMENT_METHOD_ID = UUID.randomUUID();
    private final String MOCK_TOKEN = "mock_token";

    private TopUpTransaction pendingTransaction;
    private TopUpTransaction successTransaction;
    private PaymentMethod activeMethod;
    private CreateTopUp createRequest;
    private UpdateTopUp updateRequestSuccess;
    private UpdateTopUp updateRequestCancel;
    private UserTopUpResponse mockExternalSuccess;


    @BeforeEach
    void setUp() {
        activeMethod = PaymentMethod.builder()
                .paymentMethodId(PAYMENT_METHOD_ID)
                .methodName("VA")
                .provider("BCA")
                .status(PaymentMethod.Status.ACTIVE)
                .build();

        pendingTransaction = TopUpTransaction.builder()
                .transactionId(TRANSACTION_ID)
                .endUserId(CUSTOMER_ID)
                .amount(100L)
                .paymentMethod(activeMethod) // PaymentMethod disertakan
                .status(TransactionStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();
        
        successTransaction = pendingTransaction.toBuilder()
                .status(TransactionStatus.SUCCESS)
                .build();
        
        createRequest = CreateTopUp.builder()
                .amount(100L)
                .paymentMethodId(PAYMENT_METHOD_ID)
                .build();
                
        updateRequestSuccess = UpdateTopUp.builder().newStatus(TransactionStatus.SUCCESS).build();
        updateRequestCancel = UpdateTopUp.builder().newStatus(TransactionStatus.FAILED).build();
        
        mockExternalSuccess = UserTopUpResponse.builder()
                .id(CUSTOMER_ID)
                .username("test_user")
                .saldo(1000L)
                .status("SUCCESS")
                .build();

        // Stubbing dasar untuk otorisasi
        lenient().when(jwtUtils.getTokenFromContext()).thenReturn(MOCK_TOKEN);
        lenient().when(jwtUtils.getIdFromJwtToken(MOCK_TOKEN)).thenReturn(CUSTOMER_ID);
        lenient().when(roleService.isSuperAdmin(MOCK_TOKEN)).thenReturn(true);
        
        // Stubbing convertToResponse Spy method (untuk memanggil method private/real)
        lenient().doCallRealMethod().when(topUpService).convertToResponse(any(TopUpTransaction.class));
        lenient().doCallRealMethod().when(topUpService).getCustomerTransactions(any(UUID.class));
    }
    
    private void mockAuth(boolean isAdmin, boolean isCustomer) {
        when(roleService.isSuperAdmin(MOCK_TOKEN)).thenReturn(isAdmin);
        when(roleService.isCustomer(MOCK_TOKEN)).thenReturn(isCustomer);
    }

    // ======================================================================
    // 1. GET /api/top-up/ (getAllTopUpTransactions)
    // ======================================================================

    @Test
    void testGetAllTopUpTransactions_Admin_Success() {
        // Arrange
        mockAuth(true, false);
        List<TopUpTransaction> mockList = Arrays.asList(pendingTransaction);
        when(transactionRepository.findAll()).thenReturn(mockList);

        // Act
        List<TopUpResponse> result = topUpService.getAllTopUpTransactions();

        // Assert
        assertFalse(result.isEmpty());
        verify(transactionRepository).findAll();
    }
    
    @Test
    void testGetAllTopUpTransactions_Customer_Success() {
        // Arrange
        mockAuth(false, true);
        List<TopUpTransaction> mockList = Arrays.asList(pendingTransaction);
        when(transactionRepository.findByEndUserId(CUSTOMER_ID)).thenReturn(mockList);

        // Act
        List<TopUpResponse> result = topUpService.getAllTopUpTransactions();

        // Assert
        assertFalse(result.isEmpty());
        verify(transactionRepository).findByEndUserId(CUSTOMER_ID);
        verify(transactionRepository, never()).findAll();
    }
    
    @Test
    void testGetAllTopUpTransactions_Unauthorized_ThrowsRuntimeException() {
        // Arrange
        mockAuth(false, false);

        // Act & Assert
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> {
            topUpService.getAllTopUpTransactions();
        });
        assertTrue(thrown.getMessage().contains("User not authorized"));
    }
    
    @Test
    void testGetAllTopUpTransactions_DeletedTransactionsFiltered() {
        // Arrange
        mockAuth(true, false);
        TopUpTransaction deleted = pendingTransaction.toBuilder().deletedAt(LocalDateTime.now()).build();
        List<TopUpTransaction> mockList = Arrays.asList(pendingTransaction, deleted);
        when(transactionRepository.findAll()).thenReturn(mockList);

        // Act
        List<TopUpResponse> result = topUpService.getAllTopUpTransactions();

        // Assert
        assertEquals(1, result.size());
    }
    
    // ======================================================================
    // 2. POST /api/top-up/create (createTopUp)
    // ======================================================================

    @Test
    void testCreateTopUp_Success() {
        // Arrange
        mockAuth(false, true);
        when(paymentMethodRepository.findById(PAYMENT_METHOD_ID)).thenReturn(Optional.of(activeMethod));
        when(transactionRepository.save(any(TopUpTransaction.class))).thenReturn(pendingTransaction);

        // Act
        TopUpResponse result = topUpService.createTopUp(createRequest);

        // Assert
        assertNotNull(result);
        assertEquals(TransactionStatus.PENDING, result.getStatus());
        verify(transactionRepository).save(any(TopUpTransaction.class));
    }

    @Test
    void testCreateTopUp_Failure_PaymentMethodNotFound() {
        // Arrange
        mockAuth(false, true);
        when(paymentMethodRepository.findById(PAYMENT_METHOD_ID)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(NoSuchElementException.class, () -> {
            topUpService.createTopUp(createRequest);
        }, "Payment Method tidak ditemukan");
    }

    @Test
    void testCreateTopUp_Failure_PaymentMethodInactive() {
        // Arrange
        mockAuth(false, true);
        PaymentMethod inactiveMethod = activeMethod.toBuilder().status(PaymentMethod.Status.INACTIVE).build();
        when(paymentMethodRepository.findById(PAYMENT_METHOD_ID)).thenReturn(Optional.of(inactiveMethod));

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> {
            topUpService.createTopUp(createRequest);
        }, "Payment Method tidak aktif");
    }
    
    @Test
    void testCreateTopUp_Failure_Unauthorized() {
        // Arrange
        mockAuth(true, false); // Admin mencoba create (hanya Customer)

        // Act & Assert
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> {
            topUpService.createTopUp(createRequest);
        });
        assertTrue(thrown.getMessage().contains("User not authorized to add balance"));
    }
    
    @Test
    void testCreateTopUp_Failure_NoToken() {
        // Arrange
        when(jwtUtils.getTokenFromContext()).thenReturn(null);

        // Act & Assert
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> {
            topUpService.createTopUp(createRequest);
        });
        assertTrue(thrown.getMessage().contains("Authorization token not found"));
    }
    
    // ======================================================================
    // 3. PUT /api/top-up/update-status/{id} (updateStatus)
    // ======================================================================

    @Test
    void testUpdateStatus_Success_ToSuccess() {
        // Arrange
        when(transactionRepository.findById(TRANSACTION_ID)).thenReturn(Optional.of(pendingTransaction));
        when(externalApiService.executeTopUp(CUSTOMER_ID, 100L)).thenReturn(mockExternalSuccess);
        when(transactionRepository.save(any(TopUpTransaction.class))).thenAnswer(i -> i.getArgument(0));

        // Act
        TopUpResponse result = topUpService.updateStatus(TRANSACTION_ID, updateRequestSuccess);

        // Assert
        assertEquals(TransactionStatus.SUCCESS, result.getStatus());
        verify(externalApiService).executeTopUp(CUSTOMER_ID, 100L);
    }
    
    @Test
    void testUpdateStatus_Success_ToCancelled() {
        // Arrange
        UpdateTopUp request = UpdateTopUp.builder().newStatus(TransactionStatus.FAILED).build();
        when(transactionRepository.findById(TRANSACTION_ID)).thenReturn(Optional.of(pendingTransaction));
        when(transactionRepository.save(any(TopUpTransaction.class))).thenAnswer(i -> i.getArgument(0));

        // Act
        TopUpResponse result = topUpService.updateStatus(TRANSACTION_ID, request);

        // Assert
        assertEquals(TransactionStatus.FAILED, result.getStatus());
        verify(externalApiService, never()).executeTopUp(any(), any());
    }
    
    @Test
    void testUpdateStatus_Failure_TransactionNotFound() {
        // Arrange
        when(transactionRepository.findById(TRANSACTION_ID)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(NoSuchElementException.class, () -> {
            topUpService.updateStatus(TRANSACTION_ID, updateRequestSuccess);
        }, "Transaksi tidak ditemukan");
    }

    @Test
    void testUpdateStatus_Failure_AlreadyProcessed() {
        // Arrange
        TopUpTransaction successTx = pendingTransaction.toBuilder().status(TransactionStatus.SUCCESS).build();
        when(transactionRepository.findById(TRANSACTION_ID)).thenReturn(Optional.of(successTx));

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> {
            topUpService.updateStatus(TRANSACTION_ID, updateRequestSuccess);
        }, "Transaksi sudah diverifikasi sebelumnya.");
    }

    @Test
    void testUpdateStatus_Failure_ExternalTopUpFails() {
        // Arrange
        when(transactionRepository.findById(TRANSACTION_ID)).thenReturn(Optional.of(pendingTransaction));
        when(externalApiService.executeTopUp(CUSTOMER_ID, 100L)).thenReturn(null);

        // Act & Assert
        assertThrows(RuntimeException.class, () -> {
            topUpService.updateStatus(TRANSACTION_ID, updateRequestSuccess);
        }, "Top up execution failed: response is null");
    }
    
    @Test
    void testUpdateStatus_Failure_Unauthorized() {
        // Arrange
        mockAuth(false, true); // Customer mencoba update (hanya SuperAdmin)

        // Act & Assert
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> {
            topUpService.updateStatus(TRANSACTION_ID, updateRequestSuccess);
        });
        assertTrue(thrown.getMessage().contains("User not authorized to update transaction status"));
    }
    
    // ======================================================================
    // 4. GET /api/top-up/{id} (getTransactionById)
    // ======================================================================

    @Test
    void testGetTransactionById_Success() {
        // Arrange
        when(transactionRepository.findById(TRANSACTION_ID)).thenReturn(Optional.of(pendingTransaction));

        // Act
        TopUpResponse result = topUpService.getTransactionById(TRANSACTION_ID);

        // Assert
        assertNotNull(result);
        assertEquals(100L, result.getAmount());
    }
    
    @Test
    void testGetTransactionById_Failure_TransactionNotFound() {
        // Arrange
        when(transactionRepository.findById(TRANSACTION_ID)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(NoSuchElementException.class, () -> {
            topUpService.getTransactionById(TRANSACTION_ID);
        }, "Transaksi tidak ditemukan");
    }

    @Test
    void testGetTransactionById_Failure_Deleted() {
        // Arrange
        TopUpTransaction deletedTx = pendingTransaction.toBuilder().deletedAt(LocalDateTime.now()).build();
        when(transactionRepository.findById(TRANSACTION_ID)).thenReturn(Optional.of(deletedTx));

        // Act & Assert
        assertThrows(NoSuchElementException.class, () -> {
            topUpService.getTransactionById(TRANSACTION_ID);
        }, "Transaksi tidak ditemukan");
    }
    
    @Test
    void testGetTransactionById_Failure_Unauthorized() {
        // Arrange
        mockAuth(false, true); // Customer mencoba akses (hanya SuperAdmin yang diizinkan)

        // Act & Assert
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> {
            topUpService.getTransactionById(TRANSACTION_ID);
        });
        assertTrue(thrown.getMessage().contains("User not authorized"));
    }
    
    // ======================================================================
    // 5. DELETE /api/top-up/delete/{id} (softDeleteTransaction)
    // ======================================================================

    @Test
    void testSoftDeleteTransaction_Success() {
        // Arrange
        when(transactionRepository.findById(TRANSACTION_ID)).thenReturn(Optional.of(pendingTransaction));
        
        // Act
        topUpService.softDeleteTransaction(TRANSACTION_ID);

        // Assert
        verify(transactionRepository).save(any(TopUpTransaction.class));
        // Verifikasi bahwa real method (spy) dipanggil
        verify(topUpService).softDeleteTransaction(TRANSACTION_ID); 
    }
    
    @Test
    void testSoftDeleteTransaction_Failure_TransactionNotFound() {
        // Arrange
        when(transactionRepository.findById(TRANSACTION_ID)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(NoSuchElementException.class, () -> {
            topUpService.softDeleteTransaction(TRANSACTION_ID);
        }, "Transaksi tidak ditemukan");
    }
    
    @Test
    void testSoftDeleteTransaction_Failure_Unauthorized() {
        // Arrange
        mockAuth(false, true); // Customer mencoba akses (hanya SuperAdmin yang diizinkan)

        // Act & Assert
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> {
            topUpService.softDeleteTransaction(TRANSACTION_ID);
        });
        assertTrue(thrown.getMessage().contains("User not authorized"));
    }

    // ======================================================================
    // 6. Utility (getCustomerTransactions)
    // ======================================================================
    
    @Test
    void testGetCustomerTransactions_Success_IncludesOnlyActive() {
        // Arrange
        TopUpTransaction deletedTx = pendingTransaction.toBuilder().deletedAt(LocalDateTime.now()).build();
        List<TopUpTransaction> mockList = Arrays.asList(pendingTransaction, deletedTx);
        when(transactionRepository.findByEndUserId(CUSTOMER_ID)).thenReturn(mockList);

        // Act
        List<TopUpResponse> result = topUpService.getCustomerTransactions(CUSTOMER_ID);

        // Assert
        assertEquals(1, result.size());
        assertEquals(TransactionStatus.PENDING, result.get(0).getStatus());
    }
}