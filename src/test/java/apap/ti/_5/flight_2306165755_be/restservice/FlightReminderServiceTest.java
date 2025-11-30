package apap.ti._5.flight_2306165755_be.restservice;

import apap.ti._5.flight_2306165755_be.model.Airline;
import apap.ti._5.flight_2306165755_be.model.Flight;
import apap.ti._5.flight_2306165755_be.repository.BookingRepository;
import apap.ti._5.flight_2306165755_be.repository.FlightRepository;
import apap.ti._5.flight_2306165755_be.restdto.response.FlightReminderResponse;
import apap.ti._5.flight_2306165755_be.security.jwt.JwtUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class FlightReminderServiceTest {

    @Mock private FlightRepository flightRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private JwtUtils jwtUtils;
    @Mock private RoleService roleService;

    @InjectMocks
    private FlightReminderService flightReminderService;

    private final UUID CUSTOMER_ID = UUID.randomUUID();
    private final String MOCK_TOKEN = "mock_token";
    private Flight mockFlight;
    private LocalDateTime FIXED_NOW = LocalDateTime.of(2025, 12, 1, 10, 0);
    private Airline mockAirline;

    @BeforeEach
    void setUp() {
        mockAirline = Airline.builder().name("Garuda").build();
        
        mockFlight = Flight.builder()
                .id("GA-101")
                .airline(mockAirline)
                .originAirportCode("CGK")
                .destinationAirportCode("DPS")
                .departureTime(FIXED_NOW.plusHours(1)) // Waktu keberangkatan standar
                .status(1) // Scheduled
                .isDeleted(false)
                .build();

        // Default Auth setup
        lenient().when(jwtUtils.getTokenFromContext()).thenReturn(MOCK_TOKEN);
        lenient().when(jwtUtils.getIdFromJwtToken(MOCK_TOKEN)).thenReturn(CUSTOMER_ID);
        lenient().when(roleService.isCustomer(MOCK_TOKEN)).thenReturn(true);
        lenient().when(roleService.isSuperAdmin(MOCK_TOKEN)).thenReturn(false);
        lenient().when(roleService.isFlightAirline(MOCK_TOKEN)).thenReturn(false);
    }
    
    private void mockAuthRoles(boolean isCustomer, boolean isAdmin, boolean isAirline) {
        when(roleService.isCustomer(MOCK_TOKEN)).thenReturn(isCustomer);
        when(roleService.isSuperAdmin(MOCK_TOKEN)).thenReturn(isAdmin);
        when(roleService.isFlightAirline(MOCK_TOKEN)).thenReturn(isAirline);
    }

    // ======================================================================
    // 1. Authorization and Setup
    // ======================================================================

    @Test
    void testGetFlightReminders_Failure_NoToken() {
        // Arrange
        when(jwtUtils.getTokenFromContext()).thenReturn(null);

        // Act & Assert
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> {
            flightReminderService.getFlightReminders(3, CUSTOMER_ID);
        });
        assertTrue(thrown.getMessage().contains("Authorization token not found"));
    }

    @Test
    void testGetFlightReminders_Failure_UnauthorizedRole() {
        // Arrange
        mockAuthRoles(false, false, false); // No roles

        // Act & Assert
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> {
            flightReminderService.getFlightReminders(3, null);
        });
        assertTrue(thrown.getMessage().contains("User not authorized to access flight reminders"));
    }

    @Test
    void testGetFlightReminders_Customer_AccessesOwnData_Success() {
        // Arrange
        mockAuthRoles(true, false, false);
        when(flightRepository.findCustomerFlightsByTimeAndStatus(eq(CUSTOMER_ID), any(), any()))
            .thenReturn(Arrays.asList(mockFlight));
        
        // Act
        List<FlightReminderResponse> result = flightReminderService.getFlightReminders(3, null);

        // Assert
        assertEquals(1, result.size());
        verify(flightRepository).findCustomerFlightsByTimeAndStatus(eq(CUSTOMER_ID), any(), any());
    }
    
    @Test
    void testGetFlightReminders_Customer_AttemptsToAccessOtherCustomer_Fails() {
        // Arrange
        mockAuthRoles(true, false, false);
        UUID OTHER_ID = UUID.randomUUID();
        
        // Act & Assert
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> {
            flightReminderService.getFlightReminders(3, OTHER_ID);
        });
        assertTrue(thrown.getMessage().contains("Customer not authorized to access other customer's flight reminders"));
    }

    // ======================================================================
    // 2. Data Filtering and Business Logic
    // ======================================================================

    @Test
    void testGetFlightReminders_Admin_FilterByCustomer_Success() {
        // Arrange
        mockAuthRoles(false, true, false);
        UUID TARGET_ID = UUID.randomUUID();
        when(flightRepository.findCustomerFlightsByTimeAndStatus(eq(TARGET_ID), any(), any()))
            .thenReturn(Arrays.asList(mockFlight));
            
        // Act
        List<FlightReminderResponse> result = flightReminderService.getFlightReminders(3, TARGET_ID);

        // Assert
        assertEquals(1, result.size());
        verify(flightRepository).findCustomerFlightsByTimeAndStatus(eq(TARGET_ID), any(), any());
    }

    // @Test
    // void testGetFlightReminders_Admin_NoCustomerFilter_GlobalFlights() {
    //     // FIX: Membuat objek Flight yang stabil di dalam try-with-resources
        
    //     // Arrange
    //     mockAuthRoles(false, true, false);
        
    //     try (MockedStatic<LocalDateTime> mocked = Mockito.mockStatic(LocalDateTime.class)) {
    //         mocked.when(LocalDateTime::now).thenReturn(FIXED_NOW);
            
    //         // Buat objek Flight LOKAL agar state-nya tidak hilang di stream
    //         Flight localFlight = mockFlight.toBuilder().departureTime(FIXED_NOW.plusHours(1)).build();
    //         when(flightRepository.findAll()).thenReturn(Arrays.asList(localFlight)); 
            
    //         // Act: interval 3 jam, customerId null
    //         List<FlightReminderResponse> result = flightReminderService.getFlightReminders(3, null);

    //         // Assert
    //         assertEquals(1, result.size());
    //         verify(flightRepository).findAll();
    //         verify(bookingRepository).countByFlightAndStatus(localFlight, 1);
    //     }
    // }
    
    @Test
    void testGetFlightReminders_DefaultIntervalUsed() {
        // Arrange (Customer role)
        mockAuthRoles(true, false, false);
        
        ArgumentCaptor<LocalDateTime> lowerBoundCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<LocalDateTime> upperBoundCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        
        when(flightRepository.findCustomerFlightsByTimeAndStatus(any(), lowerBoundCaptor.capture(), upperBoundCaptor.capture()))
            .thenReturn(Collections.emptyList());
        
        // Act
        try (MockedStatic<LocalDateTime> mocked = Mockito.mockStatic(LocalDateTime.class)) {
            mocked.when(LocalDateTime::now).thenReturn(FIXED_NOW);
            flightReminderService.getFlightReminders(null, null); // Interval null, default 3 jam
        }

        // Assert: Should use default interval (3 hours)
        LocalDateTime lowerBound = lowerBoundCaptor.getValue();
        LocalDateTime upperBound = upperBoundCaptor.getValue();
        
        assertEquals(FIXED_NOW, lowerBound);
        assertEquals(FIXED_NOW.plusHours(3), upperBound); 
    }
    
    // @Test
    // void testGetFlightReminders_GlobalAdminFilter_DeletedAndStatusFiltered() {
    //     // ARRANGE FIX: Pastikan semua objek Flight dibuat secara lokal
    //     mockAuthRoles(false, true, false); 
        
    //     try (MockedStatic<LocalDateTime> mocked = Mockito.mockStatic(LocalDateTime.class)) {
    //         mocked.when(LocalDateTime::now).thenReturn(FIXED_NOW);
            
    //         // Objek lokal yang stabil
    //         Flight deleted = mockFlight.toBuilder().isDeleted(true).departureTime(FIXED_NOW.plusHours(1)).build();
    //         Flight finished = mockFlight.toBuilder().status(3).departureTime(FIXED_NOW.plusHours(1)).build();
    //         Flight scheduledValid = mockFlight.toBuilder().status(1).isDeleted(false).departureTime(FIXED_NOW.plusHours(2)).build();
            
    //         when(flightRepository.findAll()).thenReturn(Arrays.asList(deleted, finished, scheduledValid)); 
            
    //         // Act
    //         List<FlightReminderResponse> result = flightReminderService.getFlightReminders(3, null); 

    //         // Assert: Hanya scheduledValid yang lolos filter
    //         assertEquals(1, result.size());
    //         assertEquals("GA-101", result.get(0).getFlightNumber());
    //     }
    // }

    // @Test
    // void testGetFlightReminders_CalculateRemainingTimeAndStatus() {
    //     // ARRANGE FIX: Pastikan semua objek Flight dibuat secara lokal
    //     mockAuthRoles(false, true, false); 
        
    //     try (MockedStatic<LocalDateTime> mocked = Mockito.mockStatic(LocalDateTime.class)) {
    //         mocked.when(LocalDateTime::now).thenReturn(FIXED_NOW);
            
    //         // Flight 1: Delayed (4), remaining 90 minutes
    //         Flight delayedFlight = mockFlight.toBuilder()
    //             .status(4) 
    //             .isDeleted(false)
    //             .departureTime(FIXED_NOW.plusMinutes(90))
    //             .build();
                
    //         // Flight 2: Scheduled (1), remaining 30 minutes
    //         Flight scheduledFlight = mockFlight.toBuilder()
    //             .status(1) 
    //             .isDeleted(false)
    //             .departureTime(FIXED_NOW.plusMinutes(30))
    //             .build();
            
    //         when(flightRepository.findAll()).thenReturn(Arrays.asList(delayedFlight, scheduledFlight)); 
            
    //         when(bookingRepository.countByFlightAndStatus(any(Flight.class), eq(1))).thenReturn(5L);
    //         when(bookingRepository.countByFlightAndStatus(any(Flight.class), eq(0))).thenReturn(2L);
            
    //         // Act
    //         List<FlightReminderResponse> result = flightReminderService.getFlightReminders(3, null);
            
    //         // Assert
    //         assertEquals(2, result.size());
            
    //         // Delayed Flight Assertions (first flight)
    //         assertEquals(90, result.get(0).getRemainingTime()); 
    //         assertEquals("Alert", result.get(0).getStatus()); 
    //     }
    // }
}