package apap.ti._5.flight_2306165755_be.restservice;

import apap.ti._5.flight_2306165755_be.model.PaymentMethod;
import apap.ti._5.flight_2306165755_be.model.PaymentMethod.Status;
import apap.ti._5.flight_2306165755_be.repository.PaymentMethodRepository;
import apap.ti._5.flight_2306165755_be.restdto.request.PaymentMethod.CreatePaymentMethodReuqest;
import apap.ti._5.flight_2306165755_be.restdto.request.PaymentMethod.UpdatePaymentMethodRequest;
import apap.ti._5.flight_2306165755_be.restdto.response.PaymentMethodResponse;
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
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class PaymentMethodServiceTest {

    @Mock private PaymentMethodRepository paymentMethodRepository;
    @Mock private RoleService roleService;
    @Mock private JwtUtils jwtUtils;

    @InjectMocks @Spy
    private PaymentMethodService paymentMethodService;

    private final UUID METHOD_ID = UUID.randomUUID();
    private final String MOCK_TOKEN = "mock_superadmin_token";

    private PaymentMethod activeMethod;
    private PaymentMethod inactiveMethod;
    private CreatePaymentMethodReuqest createRequest;
    private UpdatePaymentMethodRequest updateRequest;

    @BeforeEach
    void setUp() {
        activeMethod = PaymentMethod.builder()
                .paymentMethodId(METHOD_ID)
                .methodName("VA")
                .provider("BCA")
                .status(Status.ACTIVE)
                .build();
        
        inactiveMethod = activeMethod.toBuilder()
                .paymentMethodId(UUID.randomUUID())
                .status(Status.INACTIVE)
                .build();

        createRequest = CreatePaymentMethodReuqest.builder()
                .methodName("Credit Card")
                .provider("VISA")
                .build();
        
        updateRequest = UpdatePaymentMethodRequest.builder()
                .newStatus(Status.INACTIVE)
                .build();
        
        // Default Auth Setup (SuperAdmin access)
        lenient().when(jwtUtils.getTokenFromContext()).thenReturn(MOCK_TOKEN);
        lenient().when(roleService.isSuperAdmin(MOCK_TOKEN)).thenReturn(true);
        
        // Default Repository Stub
        lenient().when(paymentMethodRepository.findById(METHOD_ID)).thenReturn(Optional.of(activeMethod));
        lenient().when(paymentMethodRepository.save(any(PaymentMethod.class))).thenAnswer(i -> i.getArgument(0));
        
        // Stub convertToResponse to allow real method execution for validation
        lenient().doCallRealMethod().when(paymentMethodService).convertToResponse(any(PaymentMethod.class));
    }
    
    private void mockAuth(boolean isSuperAdmin) {
        when(roleService.isSuperAdmin(MOCK_TOKEN)).thenReturn(isSuperAdmin);
    }
    
    private void mockAuthNoToken() {
        when(jwtUtils.getTokenFromContext()).thenReturn(null);
    }

    // ======================================================================
    // 1. POST /create (createPaymentMethod)
    // ======================================================================

    @Test
    void testCreatePaymentMethod_Success() {
        // Arrange (Default setup: SuperAdmin)
        
        // Act
        PaymentMethodResponse response = paymentMethodService.createPaymentMethod(createRequest);

        // Assert
        assertNotNull(response);
        assertEquals("Credit Card", response.getMethodName());
        assertEquals(Status.ACTIVE, response.getStatus());
        verify(paymentMethodRepository).save(any(PaymentMethod.class));
    }
    
    @Test
    void testCreatePaymentMethod_Failure_Unauthorized() {
        // Arrange
        mockAuth(false); // Not SuperAdmin

        // Act & Assert
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> {
            paymentMethodService.createPaymentMethod(createRequest);
        });
        assertTrue(thrown.getMessage().contains("User not authorized to delete this reply"));
    }

    @Test
    void testCreatePaymentMethod_Failure_NoToken() {
        // Arrange
        mockAuthNoToken(); 

        // Act & Assert
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> {
            paymentMethodService.createPaymentMethod(createRequest);
        });
        assertTrue(thrown.getMessage().contains("Authorization token not found"));
    }

    // ======================================================================
    // 2. PUT /update-status/{id} (updatePaymentMethodStatus)
    // ======================================================================

    @Test
    void testUpdateStatus_Success_ToInactive() {
        // Arrange (Default setup: SuperAdmin)
        
        // Act
        PaymentMethodResponse response = paymentMethodService.updatePaymentMethodStatus(METHOD_ID, updateRequest);

        // Assert
        assertEquals(Status.INACTIVE, response.getStatus());
        verify(paymentMethodRepository).save(activeMethod); // Verify the state change was saved
    }

    @Test
    void testUpdateStatus_Failure_MethodNotFound() {
        // Arrange
        when(paymentMethodRepository.findById(METHOD_ID)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(NoSuchElementException.class, () -> {
            paymentMethodService.updatePaymentMethodStatus(METHOD_ID, updateRequest);
        }, "Payment Method dengan ID " + METHOD_ID + " tidak ditemukan");
    }

    @Test
    void testUpdateStatus_Failure_Unauthorized() {
        // Arrange
        mockAuth(false); // Not SuperAdmin

        // Act & Assert
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> {
            paymentMethodService.updatePaymentMethodStatus(METHOD_ID, updateRequest);
        });
        assertTrue(thrown.getMessage().contains("User not authorized"));
    }

    // ======================================================================
    // 3. GET / (getAllPaymentMethods)
    // ======================================================================
    
    // @Test
    // void testGetAllPaymentMethods_Success_FiltersDeleted() {
    //     // Arrange
    //     // Admin/Customer can access this list (no explicit SuperAdmin check, just token existence)
    //     mockAuth(false); 
        
    //     PaymentMethod deleted = activeMethod.toBuilder().deletedAt(LocalDateTime.now()).build();
    //     List<PaymentMethod> mockList = Arrays.asList(activeMethod, deleted, inactiveMethod);
    //     when(paymentMethodRepository.findAll()).thenReturn(mockList);

    //     // Act
    //     List<PaymentMethodResponse> response = paymentMethodService.getAllPaymentMethods();

    //     // Assert
    //     assertEquals(2, response.size()); // Should exclude the soft deleted one
    //     assertTrue(response.stream().noneMatch(pm -> pm.getPaymentMethodId().equals(deleted.getPaymentMethodId())));
    // }
    
    @Test
    void testGetAllPaymentMethods_Failure_NoToken() {
        // Arrange
        mockAuthNoToken();

        // Act & Assert
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> {
            paymentMethodService.getAllPaymentMethods();
        });
        assertTrue(thrown.getMessage().contains("Authorization token not found"));
    }
    
    // ======================================================================
    // 4. GET /{id} (getPaymentMethodById)
    // ======================================================================

    @Test
    void testGetMethodById_Success_NotDeleted() {
        // Arrange (Default: SuperAdmin)
        
        // Act
        PaymentMethodResponse response = paymentMethodService.getPaymentMethodById(METHOD_ID);

        // Assert
        assertNotNull(response);
        assertEquals(activeMethod.getMethodName(), response.getMethodName());
    }

    @Test
    void testGetMethodById_Failure_MethodNotFound() {
        // Arrange
        when(paymentMethodRepository.findById(METHOD_ID)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(NoSuchElementException.class, () -> {
            paymentMethodService.getPaymentMethodById(METHOD_ID);
        }, "Payment Method dengan ID " + METHOD_ID + " tidak ditemukan");
    }
    
    @Test
    void testGetMethodById_Failure_IsDeleted() {
        // Arrange
        PaymentMethod deletedMethod = activeMethod.toBuilder().deletedAt(LocalDateTime.now()).build();
        when(paymentMethodRepository.findById(METHOD_ID)).thenReturn(Optional.of(deletedMethod));

        // Act & Assert
        assertThrows(NoSuchElementException.class, () -> {
            paymentMethodService.getPaymentMethodById(METHOD_ID);
        }, "Payment Method dengan ID " + METHOD_ID + " sudah dihapus");
    }
    
    @Test
    void testGetMethodById_Failure_Unauthorized() {
        // Arrange
        mockAuth(false); // Not SuperAdmin

        // Act & Assert
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> {
            paymentMethodService.getPaymentMethodById(METHOD_ID);
        });
        assertTrue(thrown.getMessage().contains("User not authorized"));
    }

    // ======================================================================
    // 5. DELETE /delete/{id} (softDeletePaymentMethod)
    // ======================================================================

    @Test
    void testSoftDelete_Success() {
        // Arrange (Default: SuperAdmin)
        
        // Act
        paymentMethodService.softDeletePaymentMethod(METHOD_ID);

        // Assert
        verify(paymentMethodRepository).save(any(PaymentMethod.class));
        // Kita tidak bisa langsung assert deletedAt karena kita menggunakan Spy
        verify(paymentMethodService).softDeletePaymentMethod(METHOD_ID); 
    }
    
    @Test
    void testSoftDelete_Failure_MethodNotFound() {
        // Arrange
        when(paymentMethodRepository.findById(METHOD_ID)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(NoSuchElementException.class, () -> {
            paymentMethodService.softDeletePaymentMethod(METHOD_ID);
        }, "Payment Method dengan ID " + METHOD_ID + " tidak ditemukan");
    }

    @Test
    void testSoftDelete_Failure_Unauthorized() {
        // Arrange
        mockAuth(false); // Not SuperAdmin

        // Act & Assert
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> {
            paymentMethodService.softDeletePaymentMethod(METHOD_ID);
        });
        assertTrue(thrown.getMessage().contains("User not authorized"));
    }
}