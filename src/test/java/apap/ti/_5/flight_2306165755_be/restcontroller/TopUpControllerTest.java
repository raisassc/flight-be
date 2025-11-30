package apap.ti._5.flight_2306165755_be.restcontroller;

import apap.ti._5.flight_2306165755_be.model.TopUpTransaction.TransactionStatus;
import apap.ti._5.flight_2306165755_be.restdto.request.topup.CreateTopUp;
import apap.ti._5.flight_2306165755_be.restdto.request.topup.UpdateTopUp;
import apap.ti._5.flight_2306165755_be.restdto.response.BaseResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.TopUpResponse;
import apap.ti._5.flight_2306165755_be.restservice.TopUpService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TopUpControllerTest {

    @Mock private TopUpService topUpService;
    @Mock private BindingResult bindingResult;

    @InjectMocks
    private TopUpController topUpController;

    private final UUID TRANSACTION_ID = UUID.randomUUID();
    private final UUID PAYMENT_METHOD_ID = UUID.randomUUID();
    private final UUID CUSTOMER_ID = UUID.randomUUID();

    private CreateTopUp createRequest;
    private UpdateTopUp updateRequest;
    private TopUpResponse validResponse;

    @BeforeEach
    void setUp() {
        createRequest = CreateTopUp.builder()
                .amount(500L)
                .paymentMethodId(PAYMENT_METHOD_ID)
                .build();
        
        updateRequest = UpdateTopUp.builder().newStatus(TransactionStatus.SUCCESS).build();

        validResponse = TopUpResponse.builder()
                .transactionId(TRANSACTION_ID)
                .amount(500L)
                .status(TransactionStatus.PENDING)
                .paymentMethodDisplayName("BCA - VA")
                .build();
    }
    
    // ======================================================================
    // 1. POST /api/top-up/create
    // ======================================================================

    @Test
    void testCreateTopUp_Success_ReturnsCreated() {
        // Arrange
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(topUpService.createTopUp(any(CreateTopUp.class))).thenReturn(validResponse);

        // Act
        ResponseEntity<BaseResponse<TopUpResponse>> response = 
                topUpController.createTopUp(createRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("Top-Up transaction created successfully", response.getBody().getMessage());
    }

    @Test
    void testCreateTopUp_Failure_ValidationBindingError_Returns400() {
        // Arrange
        when(bindingResult.hasFieldErrors()).thenReturn(true);
        when(bindingResult.getFieldErrors()).thenReturn(Arrays.asList(
                new FieldError("createTopUp", "amount", "Amount tidak boleh kosong")
        ));

        // Act
        ResponseEntity<BaseResponse<TopUpResponse>> response = 
                topUpController.createTopUp(createRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody().getMessage().contains("Validation failed: Amount tidak boleh kosong"));
    }
    
    @Test
    void testCreateTopUp_Failure_NoSuchElementException_Returns404() {
        // Arrange (Payment Method Not Found)
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(topUpService.createTopUp(any(CreateTopUp.class)))
                .thenThrow(new NoSuchElementException("Payment Method tidak ditemukan"));

        // Act
        ResponseEntity<BaseResponse<TopUpResponse>> response = 
                topUpController.createTopUp(createRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertTrue(response.getBody().getMessage().contains("Creation failed: Payment Method tidak ditemukan"));
    }

    @Test
    void testCreateTopUp_Failure_IllegalArgumentException_Returns400() {
        // Arrange (Payment Method Inactive)
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(topUpService.createTopUp(any(CreateTopUp.class)))
                .thenThrow(new IllegalArgumentException("Payment Method tidak aktif"));

        // Act
        ResponseEntity<BaseResponse<TopUpResponse>> response = 
                topUpController.createTopUp(createRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody().getMessage().contains("Creation failed: Payment Method tidak aktif"));
    }
    
    @Test
    void testCreateTopUp_Failure_GeneralException_Returns500() {
        // Arrange
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(topUpService.createTopUp(any(CreateTopUp.class)))
                .thenThrow(new RuntimeException("Database error"));

        // Act
        ResponseEntity<BaseResponse<TopUpResponse>> response = 
                topUpController.createTopUp(createRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertTrue(response.getBody().getMessage().contains("An unexpected error occurred during top-up creation: Database error"));
    }

    // ======================================================================
    // 2. PUT /api/top-up/update-status/{id}
    // ======================================================================

    @Test
    void testUpdateStatus_Success_ReturnsOk() {
        // Arrange
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(topUpService.updateStatus(eq(TRANSACTION_ID), any(UpdateTopUp.class))).thenReturn(validResponse);

        // Act
        ResponseEntity<BaseResponse<TopUpResponse>> response = 
                topUpController.updateStatus(TRANSACTION_ID, updateRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Top-Up status successfully updated", response.getBody().getMessage());
    }

    @Test
    void testUpdateStatus_Failure_ValidationBindingError_Returns400() {
        // Arrange (Validation Errors)
        when(bindingResult.hasFieldErrors()).thenReturn(true);
        when(bindingResult.getFieldErrors()).thenReturn(Arrays.asList(
                new FieldError("updateTopUp", "newStatus", "Status baru tidak boleh kosong")
        ));

        // Act
        ResponseEntity<BaseResponse<TopUpResponse>> response = 
                topUpController.updateStatus(TRANSACTION_ID, updateRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody().getMessage().contains("Validation failed: Status baru tidak boleh kosong"));
    }
    
    @Test
    void testUpdateStatus_Failure_NoSuchElementException_Returns404() {
        // Arrange (Transaction Not Found)
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(topUpService.updateStatus(eq(TRANSACTION_ID), any(UpdateTopUp.class)))
                .thenThrow(new NoSuchElementException("Transaksi tidak ditemukan"));

        // Act
        ResponseEntity<BaseResponse<TopUpResponse>> response = 
                topUpController.updateStatus(TRANSACTION_ID, updateRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertTrue(response.getBody().getMessage().contains("Update failed: Transaksi tidak ditemukan"));
    }
    
    @Test
    void testUpdateStatus_Failure_IllegalStateException_Returns400() {
        // Arrange (Already Processed)
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(topUpService.updateStatus(eq(TRANSACTION_ID), any(UpdateTopUp.class)))
                .thenThrow(new IllegalStateException("Transaksi sudah diverifikasi sebelumnya."));

        // Act
        ResponseEntity<BaseResponse<TopUpResponse>> response = 
                topUpController.updateStatus(TRANSACTION_ID, updateRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody().getMessage().contains("Update failed: Transaksi sudah diverifikasi sebelumnya."));
    }

    @Test
    void testUpdateStatus_Failure_GeneralException_Returns500() {
        // Arrange
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(topUpService.updateStatus(eq(TRANSACTION_ID), any(UpdateTopUp.class)))
                .thenThrow(new RuntimeException("External service failed"));

        // Act
        ResponseEntity<BaseResponse<TopUpResponse>> response = 
                topUpController.updateStatus(TRANSACTION_ID, updateRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertTrue(response.getBody().getMessage().contains("An unexpected error occurred during status update: External service failed"));
    }
    
    // ======================================================================
    // 3. GET /api/top-up/ (getAllTopUps)
    // ======================================================================

    @Test
    void testGetAllTopUps_Success_ReturnsOk() {
        // Arrange
        List<TopUpResponse> mockList = Arrays.asList(validResponse);
        when(topUpService.getAllTopUpTransactions()).thenReturn(mockList);

        // Act
        ResponseEntity<BaseResponse<List<TopUpResponse>>> response = 
                topUpController.getAllTopUps();

        // Assert
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertFalse(response.getBody().getData().isEmpty());
    }

    @Test
    void testGetAllTopUps_Failure_GeneralException_Returns500() {
        // Arrange
        when(topUpService.getAllTopUpTransactions()).thenThrow(new RuntimeException("Auth token missing"));

        // Act
        ResponseEntity<BaseResponse<List<TopUpResponse>>> response = 
                topUpController.getAllTopUps();

        // Assert
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertTrue(response.getBody().getMessage().contains("An unexpected error occurred while retrieving all top-ups: Auth token missing"));
    }
    
    // ======================================================================
    // 4. GET /api/top-up/history/{id} (getCustomerHistory)
    // ======================================================================

    @Test
    void testGetCustomerHistory_Success_ReturnsOk() {
        // Arrange
        List<TopUpResponse> mockList = Arrays.asList(validResponse);
        when(topUpService.getCustomerTransactions(CUSTOMER_ID)).thenReturn(mockList);

        // Act
        ResponseEntity<BaseResponse<List<TopUpResponse>>> response = 
                topUpController.getCustomerHistory(CUSTOMER_ID);

        // Assert
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertFalse(response.getBody().getData().isEmpty());
        verify(topUpService).getCustomerTransactions(CUSTOMER_ID);
    }
    
    // ======================================================================
    // 5. GET /api/top-up/{id} (getTransactionById)
    // ======================================================================

    @Test
    void testGetTransactionById_Success_ReturnsOk() {
        // Arrange
        when(topUpService.getTransactionById(TRANSACTION_ID)).thenReturn(validResponse);

        // Act
        ResponseEntity<BaseResponse<TopUpResponse>> response = 
                topUpController.getTransactionById(TRANSACTION_ID);

        // Assert
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(TRANSACTION_ID, response.getBody().getData().getTransactionId());
    }
    
    @Test
    void testGetTransactionById_Failure_NoSuchElementException_Returns404() {
        // Arrange
        when(topUpService.getTransactionById(TRANSACTION_ID)).thenThrow(new NoSuchElementException("Transaksi tidak ditemukan"));

        // Act
        ResponseEntity<BaseResponse<TopUpResponse>> response = 
                topUpController.getTransactionById(TRANSACTION_ID);

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertTrue(response.getBody().getMessage().contains("Transaction with ID"));
        assertTrue(response.getBody().getMessage().contains("not found."));
    }
    
    // ======================================================================
    // 6. DELETE /api/top-up/delete/{id} (softDeleteTransaction)
    // ======================================================================
    
    @Test
    void testSoftDeleteTransaction_Success_ReturnsOk() {
        // Arrange: topUpService.softDeleteTransaction tidak mengembalikan nilai, hanya mengeksekusi
        doNothing().when(topUpService).softDeleteTransaction(TRANSACTION_ID);

        // Act
        ResponseEntity<BaseResponse<String>> response = 
                topUpController.softDeleteTransaction(TRANSACTION_ID);

        // Assert
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Top-Up transaction successfully soft-deleted.", response.getBody().getMessage());
    }

    @Test
    void testSoftDeleteTransaction_Failure_NoSuchElementException_Returns404() {
        // Arrange
        doThrow(new NoSuchElementException("Transaksi tidak ditemukan")).when(topUpService).softDeleteTransaction(TRANSACTION_ID);

        // Act
        ResponseEntity<BaseResponse<String>> response = 
                topUpController.softDeleteTransaction(TRANSACTION_ID);

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertTrue(response.getBody().getMessage().contains("Deletion failed: Transaksi tidak ditemukan"));
    }

    @Test
    void testSoftDeleteTransaction_Failure_GeneralException_Returns500() {
        // Arrange
        doThrow(new RuntimeException("DB connection error")).when(topUpService).softDeleteTransaction(TRANSACTION_ID);

        // Act
        ResponseEntity<BaseResponse<String>> response = 
                topUpController.softDeleteTransaction(TRANSACTION_ID);

        // Assert
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertTrue(response.getBody().getMessage().contains("An unexpected error occurred during soft-delete: DB connection error"));
    }
}