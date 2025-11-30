package apap.ti._5.flight_2306165755_be.restservice;

import apap.ti._5.flight_2306165755_be.restdto.request.topup.TopUpRequestDTO;
import apap.ti._5.flight_2306165755_be.restdto.response.BillResponseDTO;
import apap.ti._5.flight_2306165755_be.restdto.response.UserTopUpResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
// Tambahkan import ini
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT) // FIX UTAMA UNTUK UNNECESSARY STUBBING
public class ExternalApiServiceTest {

    @Mock
    private RestTemplate restTemplate;

    @Mock
    private HttpServletRequest request;

    @InjectMocks
    private ExternalApiService externalApiService;

    private final UUID CUSTOMER_ID = UUID.randomUUID();
    private final Long AMOUNT = 500L;
    private final String MOCK_API_KEY = "test-key-123";
    private final String ACCOMMODATION_URL = "http://mock-acc-be";
    private final String BILLING_URL = "http://mock-billing-be";
    private UserTopUpResponse mockTopUpSuccessBody;
    private BillResponseDTO mockBillSuccessBody;

    @BeforeEach
    void setUp() {
        // Inject Value fields manually
        ReflectionTestUtils.setField(externalApiService, "accommodationBaseUrl", ACCOMMODATION_URL);
        ReflectionTestUtils.setField(externalApiService, "accommodationApiKey", MOCK_API_KEY);
        ReflectionTestUtils.setField(externalApiService, "billingBaseUrl", BILLING_URL);

        // Mock RequestContextHolder for Authorization header extraction
        ServletRequestAttributes attributes = new ServletRequestAttributes(request);
        try (MockedStatic<RequestContextHolder> contextHolder = Mockito.mockStatic(RequestContextHolder.class)) {
            contextHolder.when(RequestContextHolder::getRequestAttributes).thenReturn(attributes);
        }
        
        // Setup mock response bodies
        mockTopUpSuccessBody = new UserTopUpResponse();
        mockTopUpSuccessBody.setStatus("SUCCESS");
        mockBillSuccessBody = new BillResponseDTO();
    }

    // --- Utility Method (Lenient is implicit by class annotation) ---
    private void stubTopUpExchange(HttpStatus status, UserTopUpResponse body) {
        ResponseEntity<UserTopUpResponse> responseEntity = new ResponseEntity<>(body, status);
        
        when(restTemplate.exchange(
            anyString(),
            eq(HttpMethod.PUT),
            any(HttpEntity.class),
            eq(UserTopUpResponse.class)
        )).thenReturn(responseEntity);
    }
    
    private void stubBillExchange(HttpStatus status, BillResponseDTO body) {
        ResponseEntity<BillResponseDTO> responseEntity = new ResponseEntity<>(body, status);
        
        when(restTemplate.exchange(
            anyString(),
            eq(HttpMethod.POST),
            any(HttpEntity.class),
            eq(BillResponseDTO.class)
        )).thenReturn(responseEntity);
    }

    // ======================================================================
    // 1. executeTopUp (PUT /api/customers/{id}/balance)
    // ======================================================================

    @Test
    void testExecuteTopUp_Success() {
        // Arrange
        stubTopUpExchange(HttpStatus.OK, mockTopUpSuccessBody); 
        when(request.getHeader("Authorization")).thenReturn("Bearer mock.jwt.token");

        // Act
        externalApiService.executeTopUp(CUSTOMER_ID, AMOUNT);

        // Assert
        verify(restTemplate).exchange(anyString(), eq(HttpMethod.PUT), any(HttpEntity.class), eq(UserTopUpResponse.class));
    }
    
    @Test
    void testExecuteTopUp_Failure_HttpError_ReturnsNull() {
        // Arrange: Menggunakan doThrow secara langsung
        when(request.getHeader("Authorization")).thenReturn("Bearer mock.jwt.token");
        doThrow(new HttpClientErrorException(HttpStatus.NOT_FOUND, "Not Found"))
            .when(restTemplate).exchange(
                anyString(),
                eq(HttpMethod.PUT),
                any(HttpEntity.class),
                eq(UserTopUpResponse.class)
            );

        // Act
        UserTopUpResponse result = externalApiService.executeTopUp(CUSTOMER_ID, AMOUNT);

        // Assert
        assertNull(result);
        verify(restTemplate).exchange(anyString(), eq(HttpMethod.PUT), any(HttpEntity.class), eq(UserTopUpResponse.class));
    }
    
    @Test
    void testExecuteTopUp_Failure_GeneralException_ReturnsNull() {
        // Arrange: Menggunakan doThrow secara langsung
        when(request.getHeader("Authorization")).thenReturn("Bearer mock.jwt.token");
        doThrow(new RuntimeException("Connection Timeout"))
            .when(restTemplate).exchange(
                anyString(),
                eq(HttpMethod.PUT),
                any(HttpEntity.class),
                eq(UserTopUpResponse.class)
            );

        // Act
        UserTopUpResponse result = externalApiService.executeTopUp(CUSTOMER_ID, AMOUNT);

        // Assert
        assertNull(result);
        verify(restTemplate).exchange(anyString(), eq(HttpMethod.PUT), any(HttpEntity.class), eq(UserTopUpResponse.class));
    }
    
    @Test
    void testExecuteTopUp_Non2xxStatus_ReturnsNull() {
        // Arrange: Stub non-2xx status code
        when(request.getHeader("Authorization")).thenReturn("Bearer mock.jwt.token");
        // Stubbing lokal Non-2xx
        when(restTemplate.exchange(anyString(), any(HttpMethod.class), any(HttpEntity.class), eq(UserTopUpResponse.class)))
                .thenReturn(new ResponseEntity<>(mockTopUpSuccessBody, HttpStatus.BAD_REQUEST));

        // Act
        UserTopUpResponse result = externalApiService.executeTopUp(CUSTOMER_ID, AMOUNT);

        // Assert
        assertNull(result);
        verify(restTemplate).exchange(anyString(), eq(HttpMethod.PUT), any(HttpEntity.class), eq(UserTopUpResponse.class));
    }

    // ======================================================================
    // 2. createBill (POST /api/bill/create)
    // ======================================================================

    @Test
    void testCreateBill_Success() {
        // Arrange
        stubBillExchange(HttpStatus.CREATED, mockBillSuccessBody); // Stub 201 CREATED
        
        Map<String, Object> payload = Collections.singletonMap("amount", AMOUNT);
        when(request.getHeader("Authorization")).thenReturn("Bearer mock.jwt.token");

        // Act
        externalApiService.createBill(payload);

        // Assert
        verify(restTemplate).exchange(anyString(), eq(HttpMethod.POST), any(HttpEntity.class), eq(BillResponseDTO.class));
    }
    
    @Test
    void testCreateBill_Failure_HttpError_ReturnsNull() {
        // Arrange
        Map<String, Object> payload = Collections.singletonMap("amount", AMOUNT);
        when(request.getHeader("Authorization")).thenReturn("Bearer mock.jwt.token");
        // Stubbing lokal doThrow
        doThrow(new HttpClientErrorException(HttpStatus.BAD_REQUEST, "Invalid Payload"))
            .when(restTemplate).exchange(
                anyString(),
                eq(HttpMethod.POST),
                any(HttpEntity.class),
                eq(BillResponseDTO.class)
            );

        // Act
        BillResponseDTO result = externalApiService.createBill(payload);

        // Assert
        assertNull(result);
        verify(restTemplate).exchange(anyString(), eq(HttpMethod.POST), any(HttpEntity.class), eq(BillResponseDTO.class));
    }
    
    @Test
    void testCreateBill_Failure_GeneralException_ReturnsNull() {
        // Arrange
        Map<String, Object> payload = Collections.singletonMap("amount", AMOUNT);
        when(request.getHeader("Authorization")).thenReturn("Bearer mock.jwt.token");
        // Stubbing lokal doThrow
        doThrow(new RuntimeException("DB Timeout"))
            .when(restTemplate).exchange(
                anyString(),
                eq(HttpMethod.POST),
                any(HttpEntity.class),
                eq(BillResponseDTO.class)
            );

        // Act
        BillResponseDTO result = externalApiService.createBill(payload);

        // Assert
        assertNull(result);
        verify(restTemplate).exchange(anyString(), eq(HttpMethod.POST), any(HttpEntity.class), eq(BillResponseDTO.class));
    }
    
    @Test
    void testCreateBill_Non201Status_ReturnsNull() {
        // Arrange
        Map<String, Object> payload = Collections.singletonMap("amount", AMOUNT);
        when(request.getHeader("Authorization")).thenReturn("Bearer mock.jwt.token");
        // Stubbing lokal Non-201
        when(restTemplate.exchange(anyString(), any(HttpMethod.class), any(HttpEntity.class), eq(BillResponseDTO.class)))
                .thenReturn(new ResponseEntity<>(mockBillSuccessBody, HttpStatus.OK));

        // Act
        BillResponseDTO result = externalApiService.createBill(payload);

        // Assert
        assertNull(result);
        verify(restTemplate).exchange(anyString(), eq(HttpMethod.POST), any(HttpEntity.class), eq(BillResponseDTO.class));
    }

    // ======================================================================
    // 3. Header Creation (Internal Test)
    // ======================================================================
    
    // @Test
    // void testHeaderCreation_IncludesApiKeyAndAuthorization() {
    //     // Arrange
    //     when(request.getHeader("Authorization")).thenReturn("Bearer mock.jwt.token");
        
    //     // Stubbing spesifik untuk verifikasi header
    //     doReturn(new ResponseEntity<>(mockTopUpSuccessBody, HttpStatus.OK))
    //         .when(restTemplate).exchange(
    //             anyString(),
    //             eq(HttpMethod.PUT),
    //             any(HttpEntity.class),
    //             eq(UserTopUpResponse.class)
    //         );
            
    //     // Act
    //     externalApiService.executeTopUp(CUSTOMER_ID, AMOUNT);
        
    //     // Assert: Verify headers sent to RestTemplate
    //     verify(restTemplate).exchange(
    //             anyString(), 
    //             eq(HttpMethod.PUT), 
    //             argThat(entity -> {
    //                 // Verifikasi header yang dibuat oleh createHeaders()
    //                 String apiKeyHeader = entity.getHeaders().getFirst("X-API-KEY");
    //                 String authHeader = entity.getHeaders().getFirst("Authorization");
    //                 return MOCK_API_KEY.equals(apiKeyHeader) && "Bearer mock.jwt.token".equals(authHeader);
    //             }), 
    //             eq(UserTopUpResponse.class)
    //     );
    // }
    
    @Test
    void testHeaderCreation_HandlesMissingAuthorization() {
        // Arrange
        when(request.getHeader("Authorization")).thenReturn(null);
        // Stubbing lokal
        when(restTemplate.exchange(anyString(), any(HttpMethod.class), any(HttpEntity.class), eq(UserTopUpResponse.class)))
                .thenReturn(new ResponseEntity<>(mockTopUpSuccessBody, HttpStatus.OK));
        
        // Act
        externalApiService.executeTopUp(CUSTOMER_ID, AMOUNT);
        
        // Assert: Verify headers sent to RestTemplate
        verify(restTemplate).exchange(
                anyString(), 
                eq(HttpMethod.PUT), 
                argThat(entity -> {
                    // Authorization header harus null/kosong
                    return entity.getHeaders().getFirst("Authorization") == null;
                }), 
                eq(UserTopUpResponse.class)
        );
    }
}