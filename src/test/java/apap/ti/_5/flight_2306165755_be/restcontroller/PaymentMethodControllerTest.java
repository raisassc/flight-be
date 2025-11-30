package apap.ti._5.flight_2306165755_be.restcontroller;

import apap.ti._5.flight_2306165755_be.model.PaymentMethod.Status;
import apap.ti._5.flight_2306165755_be.restdto.request.PaymentMethod.CreatePaymentMethodReuqest;
import apap.ti._5.flight_2306165755_be.restdto.request.PaymentMethod.UpdatePaymentMethodRequest;
import apap.ti._5.flight_2306165755_be.restdto.response.BaseResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.PaymentMethodResponse;
import apap.ti._5.flight_2306165755_be.restservice.PaymentMethodService;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PaymentMethodControllerTest {

    @Mock private PaymentMethodService paymentMethodService;
    @Mock private BindingResult bindingResult;

    @InjectMocks
    private PaymentMethodController paymentMethodController;

    private final UUID METHOD_ID = UUID.randomUUID();
    private CreatePaymentMethodReuqest createRequest;
    private UpdatePaymentMethodRequest updateRequest;
    private PaymentMethodResponse validResponse;

    @BeforeEach
    void setUp() {
        createRequest = CreatePaymentMethodReuqest.builder()
                .methodName("E-Wallet")
                .provider("GOPAY")
                .build();
        
        updateRequest = UpdatePaymentMethodRequest.builder()
                .newStatus(Status.INACTIVE)
                .build();

        validResponse = PaymentMethodResponse.builder()
                .paymentMethodId(METHOD_ID)
                .methodName("E-Wallet")
                .provider("GOPAY")
                .status(Status.ACTIVE)
                .build();
    }

    // ======================================================================
    // 1. GET /api/payment-methods
    // ======================================================================

    @Test
    void testGetAllPaymentMethods_Success_ReturnsOk() {
        // Arrange
        List<PaymentMethodResponse> mockList = Arrays.asList(validResponse);
        when(paymentMethodService.getAllPaymentMethods()).thenReturn(mockList);

        // Act
        ResponseEntity<BaseResponse<List<PaymentMethodResponse>>> responseEntity = 
                paymentMethodController.getAllPaymentMethods();

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals(1, responseEntity.getBody().getData().size());
        assertEquals("Payment methods retrieved successfully", responseEntity.getBody().getMessage());
    }

    // ======================================================================
    // 2. GET /api/payment-methods/{id}
    // ======================================================================

    @Test
    void testGetPaymentMethodById_Success_ReturnsOk() {
        // Arrange
        when(paymentMethodService.getPaymentMethodById(METHOD_ID)).thenReturn(validResponse);

        // Act
        ResponseEntity<BaseResponse<PaymentMethodResponse>> responseEntity = 
                paymentMethodController.getPaymentMethodById(METHOD_ID);

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals(METHOD_ID, responseEntity.getBody().getData().getPaymentMethodId());
    }
    
    @Test
    void testGetPaymentMethodById_Failure_NoSuchElementException_Returns404() {
        // Arrange
        when(paymentMethodService.getPaymentMethodById(METHOD_ID))
                .thenThrow(new NoSuchElementException("Method tidak ditemukan"));

        // Act
        ResponseEntity<BaseResponse<PaymentMethodResponse>> responseEntity = 
                paymentMethodController.getPaymentMethodById(METHOD_ID);

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, responseEntity.getStatusCode());
        assertTrue(responseEntity.getBody().getMessage().contains("Method tidak ditemukan"));
    }

    @Test
    void testGetPaymentMethodById_Failure_GeneralException_Returns500() {
        // Arrange
        when(paymentMethodService.getPaymentMethodById(METHOD_ID))
                .thenThrow(new RuntimeException("Database down"));

        // Act
        ResponseEntity<BaseResponse<PaymentMethodResponse>> responseEntity = 
                paymentMethodController.getPaymentMethodById(METHOD_ID);

        // Assert
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, responseEntity.getStatusCode());
        assertTrue(responseEntity.getBody().getMessage().contains("Database down"));
    }

    // ======================================================================
    // 3. POST /api/payment-methods/create
    // ======================================================================

    @Test
    void testCreatePaymentMethod_Success_ReturnsCreated() {
        // Arrange
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(paymentMethodService.createPaymentMethod(any(CreatePaymentMethodReuqest.class))).thenReturn(validResponse);

        // Act
        ResponseEntity<BaseResponse<PaymentMethodResponse>> responseEntity = 
                paymentMethodController.createPaymentMethod(createRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.CREATED, responseEntity.getStatusCode());
        assertEquals("Payment method created successfully", responseEntity.getBody().getMessage());
    }

    @Test
    void testCreatePaymentMethod_Failure_ValidationBindingError_Returns400() {
        // Arrange (MethodName blank)
        when(bindingResult.hasFieldErrors()).thenReturn(true);
        when(bindingResult.getFieldErrors()).thenReturn(Arrays.asList(
                new FieldError("request", "methodName", "Method Name tidak boleh kosong")
        ));

        // Act
        ResponseEntity<BaseResponse<PaymentMethodResponse>> responseEntity = 
                paymentMethodController.createPaymentMethod(createRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, responseEntity.getStatusCode());
        assertTrue(responseEntity.getBody().getMessage().contains("Validation failed: Method Name tidak boleh kosong"));
    }

    @Test
    void testCreatePaymentMethod_Failure_GeneralException_Returns500() {
        // Arrange (Service throws RuntimeException due to Auth check in service)
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(paymentMethodService.createPaymentMethod(any(CreatePaymentMethodReuqest.class)))
                .thenThrow(new RuntimeException("Auth check failed"));

        // Act
        ResponseEntity<BaseResponse<PaymentMethodResponse>> responseEntity = 
                paymentMethodController.createPaymentMethod(createRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, responseEntity.getStatusCode());
        assertTrue(responseEntity.getBody().getMessage().contains("Auth check failed"));
    }
    
    // ======================================================================
    // 4. PUT /api/payment-methods/update-status/{id}
    // ======================================================================

    @Test
    void testUpdateStatus_Success_ReturnsOk() {
        // Arrange
        PaymentMethodResponse updatedResponse = validResponse.toBuilder().status(Status.INACTIVE).build();
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(paymentMethodService.updatePaymentMethodStatus(eq(METHOD_ID), any(UpdatePaymentMethodRequest.class))).thenReturn(updatedResponse);

        // Act
        ResponseEntity<BaseResponse<PaymentMethodResponse>> responseEntity = 
                paymentMethodController.updateStatus(METHOD_ID, updateRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals("Payment method status successfully updated", responseEntity.getBody().getMessage());
    }

    @Test
    void testUpdateStatus_Failure_ValidationBindingError_Returns400() {
        // Arrange (Status newStatus null)
        when(bindingResult.hasFieldErrors()).thenReturn(true);
        when(bindingResult.getFieldErrors()).thenReturn(Arrays.asList(
                new FieldError("request", "newStatus", "Status baru tidak boleh kosong")
        ));

        // Act
        ResponseEntity<BaseResponse<PaymentMethodResponse>> responseEntity = 
                paymentMethodController.updateStatus(METHOD_ID, updateRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, responseEntity.getStatusCode());
        assertTrue(responseEntity.getBody().getMessage().contains("Validation failed: Status baru tidak boleh kosong"));
    }

    @Test
    void testUpdateStatus_Failure_NoSuchElementException_Returns404() {
        // Arrange
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(paymentMethodService.updatePaymentMethodStatus(eq(METHOD_ID), any(UpdatePaymentMethodRequest.class)))
                .thenThrow(new NoSuchElementException("Method tidak ditemukan"));

        // Act
        ResponseEntity<BaseResponse<PaymentMethodResponse>> responseEntity = 
                paymentMethodController.updateStatus(METHOD_ID, updateRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, responseEntity.getStatusCode());
        assertTrue(responseEntity.getBody().getMessage().contains("Update failed: Method tidak ditemukan"));
    }

    @Test
    void testUpdateStatus_Failure_GeneralException_Returns500() {
        // Arrange
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(paymentMethodService.updatePaymentMethodStatus(eq(METHOD_ID), any(UpdatePaymentMethodRequest.class)))
                .thenThrow(new RuntimeException("DB update failed"));

        // Act
        ResponseEntity<BaseResponse<PaymentMethodResponse>> responseEntity = 
                paymentMethodController.updateStatus(METHOD_ID, updateRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, responseEntity.getStatusCode());
        assertTrue(responseEntity.getBody().getMessage().contains("An unexpected error occurred during status update: DB update failed"));
    }

    // ======================================================================
    // 5. DELETE /api/payment-methods/delete/{id}
    // ======================================================================

    @Test
    void testSoftDeletePaymentMethod_Success_ReturnsOk() {
        // Arrange
        doNothing().when(paymentMethodService).softDeletePaymentMethod(METHOD_ID);

        // Act
        ResponseEntity<BaseResponse<String>> responseEntity = 
                paymentMethodController.softDeletePaymentMethod(METHOD_ID);

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals("Payment method successfully soft-deleted.", responseEntity.getBody().getMessage());
        verify(paymentMethodService).softDeletePaymentMethod(METHOD_ID);
    }

    @Test
    void testSoftDeletePaymentMethod_Failure_NoSuchElementException_Returns404() {
        // Arrange
        doThrow(new NoSuchElementException("Method tidak ditemukan")).when(paymentMethodService).softDeletePaymentMethod(METHOD_ID);

        // Act
        ResponseEntity<BaseResponse<String>> responseEntity = 
                paymentMethodController.softDeletePaymentMethod(METHOD_ID);

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, responseEntity.getStatusCode());
        assertTrue(responseEntity.getBody().getMessage().contains("Deletion failed: Method tidak ditemukan"));
    }

    @Test
    void testSoftDeletePaymentMethod_Failure_GeneralException_Returns500() {
        // Arrange
        doThrow(new RuntimeException("DB down")).when(paymentMethodService).softDeletePaymentMethod(METHOD_ID);

        // Act
        ResponseEntity<BaseResponse<String>> responseEntity = 
                paymentMethodController.softDeletePaymentMethod(METHOD_ID);

        // Assert
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, responseEntity.getStatusCode());
        assertTrue(responseEntity.getBody().getMessage().contains("An unexpected error occurred during soft-delete: DB down"));
    }
}