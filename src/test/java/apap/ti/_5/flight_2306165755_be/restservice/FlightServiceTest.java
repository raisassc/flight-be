package apap.ti._5.flight_2306165755_be.restservice;

import apap.ti._5.flight_2306165755_be.model.*;
import apap.ti._5.flight_2306165755_be.repository.*;
import apap.ti._5.flight_2306165755_be.restdto.request.ClassFlightRequest;
import apap.ti._5.flight_2306165755_be.restdto.request.FlightAddRequest;
import apap.ti._5.flight_2306165755_be.restdto.response.ClassFlightResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.FlightResponse;
import apap.ti._5.flight_2306165755_be.security.jwt.JwtUtils;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;
import org.mockito.Spy;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class FlightServiceTest {

    @Mock private FlightRepository flightRepository;
    @Mock private AirlineRepository airlineRepository;
    @Mock private AirplaneRepository airplaneRepository;
    @Mock private ClassFlightService classFlightService;
    @Mock private BookingService bookingService;
    @Mock private RoleService roleService; // New Mock
    @Mock private JwtUtils jwtUtils; // New Mock

    @InjectMocks @Spy
    private FlightService flightService;

    private Airline testAirline;
    private Airplane testAirplane;
    private Flight testFlight;
    private FlightAddRequest testRequest;
    private ClassFlight testClassFlight;
    private final LocalDateTime FIXED_NOW = LocalDateTime.of(2025, 11, 7, 10, 0, 0);
    private final String FLIGHT_ID = "GA-ABC-001";
    private final String AIRPLANE_ID = "GA-ABC";

    @BeforeEach
    void setUp() {
        testAirline = Airline.builder().id("GA").name("Garuda").build();
        testAirplane = Airplane.builder().id(AIRPLANE_ID).seatCapacity(150).isDeleted(false).build();

        testClassFlight = ClassFlight.builder()
                .id(1).classType("Economy").flight(null).price(100.0f)
                .seatCapacity(100).availableSeats(90).build();

        testFlight = Flight.builder()
                .id(FLIGHT_ID).airline(testAirline).airplane(testAirplane)
                .originAirportCode("CGK").destinationAirportCode("DPS")
                .departureTime(FIXED_NOW.plusHours(1))
                .arrivalTime(FIXED_NOW.plusHours(3))
                .terminal("T3").gate("G10").baggageAllowance(20)
                .facilities("Wi-Fi, Meal") 
                .status(1).isDeleted(false) // Scheduled
                .classes(new ArrayList<>(Arrays.asList(testClassFlight)))
                .build();

        testClassFlight.setFlight(testFlight);

        testRequest = FlightAddRequest.builder()
                .airlineId("GA").airplaneId(AIRPLANE_ID)
                .departureTime(FIXED_NOW.plusHours(5)) // 15:00
                .arrivalTime(FIXED_NOW.plusHours(7))    // 17:00
                .originAirport("CGK").destinationAirport("DPS")
                .terminal("T3").gate("G11").baggageAllowance(25)
                .facilities(Arrays.asList("Wi-Fi", "Meal"))
                .classes(Arrays.asList(new ClassFlightRequest(null, "Business", 20, 500.0f)))
                .build();
        
        lenient().when(classFlightService.convertToResponse(any(ClassFlight.class))).thenReturn(new ClassFlightResponse());
        
        // STUBBING UMUM UNTUK CREATE/UPDATE
        lenient().when(airlineRepository.findById(testRequest.getAirlineId())).thenReturn(Optional.of(testAirline));
        lenient().when(airplaneRepository.findByIdAndIsDeletedIsFalse(testRequest.getAirplaneId())).thenReturn(Optional.of(testAirplane));
    }

    // --- Test updateStatus (ALL BRANCHES) ---

    @Test
    void testUpdateStatus_ScheduledToInFlight() {
        try (MockedStatic<LocalDateTime> mocked = Mockito.mockStatic(LocalDateTime.class)) {
            LocalDateTime departure = FIXED_NOW.minusHours(1);
            LocalDateTime arrival = FIXED_NOW.plusHours(1);
            testFlight.setDepartureTime(departure);
            testFlight.setArrivalTime(arrival);
            testFlight.setStatus(1); 
            
            mocked.when(LocalDateTime::now).thenReturn(FIXED_NOW); 

            flightService.updateStatus(Arrays.asList(testFlight));

            ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);
            verify(flightRepository, times(1)).saveAll(captor.capture());
            assertEquals(2, ((Flight) captor.getValue().get(0)).getStatus()); // In Flight
        }
    }

    @Test
    void testUpdateStatus_InFlightToFinished() {
        // ... (Test sudah benar)
        try (MockedStatic<LocalDateTime> mocked = Mockito.mockStatic(LocalDateTime.class)) {
            LocalDateTime arrival = FIXED_NOW.minusHours(1);
            testFlight.setDepartureTime(FIXED_NOW.minusHours(3));
            testFlight.setArrivalTime(arrival);
            testFlight.setStatus(2); // In Flight
            
            mocked.when(LocalDateTime::now).thenReturn(FIXED_NOW); 

            flightService.updateStatus(Arrays.asList(testFlight));

            ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);
            verify(flightRepository, times(1)).saveAll(captor.capture());
            assertEquals(3, ((Flight) captor.getValue().get(0)).getStatus()); // Finished
        }
    }
    
    @Test
    void testUpdateStatus_NoChangeNeeded() {
        // ... (Test sudah benar)
        try (MockedStatic<LocalDateTime> mocked = Mockito.mockStatic(LocalDateTime.class)) {
            testFlight.setDepartureTime(FIXED_NOW.plusHours(1));
            testFlight.setArrivalTime(FIXED_NOW.plusHours(3));
            mocked.when(LocalDateTime::now).thenReturn(FIXED_NOW); 

            flightService.updateStatus(Arrays.asList(testFlight));

            verify(flightRepository, never()).saveAll(anyList());
        }
    }
    
    @Test
    void testUpdateStatus_StatusSkipped_Cancelled() {
        // Status 5 (Cancelled) harus dilewati
        testFlight.setStatus(5);
        flightService.updateStatus(Arrays.asList(testFlight));
        verify(flightRepository, never()).saveAll(anyList());
    }
    
    @Test
    void testUpdateStatus_StatusSkipped_Finished() {
        // Status 3 (Finished) harus dilewati
        testFlight.setStatus(3);
        flightService.updateStatus(Arrays.asList(testFlight));
        verify(flightRepository, never()).saveAll(anyList());
    }


    @Test
    void testActiveFlightsToday_Success() {
        when(flightRepository.findActiveFlightsToday(any(), any())).thenReturn(Arrays.asList(testFlight, testFlight));
        assertEquals(2, flightService.activeFlightsToday());
    }

    @Test
    void testCalculateDurationString_ValidDuration_ExactlyOneHour() {
        LocalDateTime dep = FIXED_NOW;
        LocalDateTime arr = FIXED_NOW.plusHours(1);
        assertEquals("1h 0m", flightService.calculateDurationString(dep, arr));
    }
    
    @Test
    void testCalculateDurationString_InvalidDeparture() {
        assertEquals("Invalid Time", flightService.calculateDurationString(null, FIXED_NOW));
    }

    @Test
    void testCalculateDurationString_ArrivalBeforeDeparture() {
        LocalDateTime dep = FIXED_NOW.plusHours(1);
        LocalDateTime arr = FIXED_NOW;
        assertEquals("Invalid Time", flightService.calculateDurationString(dep, arr));
    }
    
    // --- Test status (ALL BRANCHES) ---
    
    @Test
    void testStatus_Unknown() {
        assertNull(flightService.status(99));
    }

    // --- Test convertToResponse ---

    @Test
    void testConvertToResponse_Success() {
        FlightResponse response = flightService.convertToResponse(testFlight);

        assertNotNull(response);
        assertEquals(FLIGHT_ID, response.getId());
        assertEquals(1, response.getClasses().size());
        // Cek facilities yang di-join
        assertTrue(response.getFacilities().contains("Wi-Fi, Meal")); 
    }

    @Test
    void testConvertToResponse_NullFlight() {
        assertNull(flightService.convertToResponse(null));
    }

    // --- Test checkAnotherFlight (ALL BRANCHES) ---
    // CATATAN: Logika service Anda di checkAnotherFlight mengandung BUG:
    // Kondisi konflik: (flight.getArrivalTime().isAfter(departureTime)) && (flight.getDepartureTime().isBefore(departureTime))
    // Kondisi kedua (getDepartureTime().isBefore(departureTime)) mungkin selalu TRUE.
    // Kita akan menguji logika yang ada.

    @Test
    void testCheckAnotherFlight_ConflictFound_BasedOnServiceLogic() {
        // ARRANGE: Old flight tiba 16:00. New departure jam 15:00.
        // Old departure jam 14:00.
        // Konkisi di service: 
        // (16:00 isAfter 15:00) -> TRUE
        // (14:00 isBefore 15:00) -> TRUE
        // Hasil: TRUE (KONFLIK)
        
        LocalDateTime newDeparture = testRequest.getDepartureTime(); // 15:00 (FIXED_NOW.plusHours(5))
        
        Flight conflictingFlight = Flight.builder()
                .airplane(testAirplane)
                .arrivalTime(newDeparture.plusHours(1))  // 16:00
                .departureTime(newDeparture.minusHours(1)) // 14:00
                .build();
        
        when(flightRepository.findActiveFlights()).thenReturn(Arrays.asList(conflictingFlight));
        
        Flight result = flightService.checkAnotherFlight(testAirplane, newDeparture);

        assertNotNull(result, "Should return conflicting flight.");
        assertEquals(conflictingFlight, result);
    }
    
    @Test
    void testCheckAnotherFlight_NoConflict_ArrivalBeforeNewDeparture() {
        // ARRANGE: Old flight tiba jam 14:00. New flight departs jam 15:00.
        // Old departure jam 13:00.
        // Konkisi di service: 
        // (14:00 isAfter 15:00) -> FALSE
        // (13:00 isBefore 15:00) -> TRUE
        // Hasil: FALSE
        
        LocalDateTime newDeparture = testRequest.getDepartureTime(); // 15:00
        
        Flight nonConflictingFlight = Flight.builder()
                .airplane(testAirplane)
                .arrivalTime(newDeparture.minusHours(1)) // 14:00
                .departureTime(newDeparture.minusHours(2)) // 13:00
                .build();
        
        when(flightRepository.findActiveFlights()).thenReturn(Arrays.asList(nonConflictingFlight));
        
        Flight result = flightService.checkAnotherFlight(testAirplane, newDeparture);

        assertNull(result, "Should return null.");
    }

    @Test
    void testCheckAnotherFlight_NoConflict_DepartureNotBeforeNewDeparture() {
        LocalDateTime newDeparture = testRequest.getDepartureTime(); // 15:00
        
        Flight nonConflictingFlight = Flight.builder()
                .airplane(testAirplane)
                .arrivalTime(newDeparture.plusHours(1))  // 16:00
                .departureTime(newDeparture.plusMinutes(30)) // 15:30
                .build();
        
        when(flightRepository.findActiveFlights()).thenReturn(Arrays.asList(nonConflictingFlight));
        
        Flight result = flightService.checkAnotherFlight(testAirplane, newDeparture);

        assertNull(result, "Should return null (second condition false).");
    }

    // --- Test generateNewFlightId (ALL BRANCHES) ---

    @Test
    void testGenerateNewFlightId_FirstSequence() {
        when(flightRepository.findMaxSequenceByAirplaneId(AIRPLANE_ID)).thenReturn(Optional.empty());
        String newId = flightService.generateNewFlightId(testAirplane);
        assertEquals(AIRPLANE_ID + "-001", newId);
    }
    
    @Test
    void testGenerateNewFlightId_NextSequence() {
        when(flightRepository.findMaxSequenceByAirplaneId(AIRPLANE_ID)).thenReturn(Optional.of("005"));
        String newId = flightService.generateNewFlightId(testAirplane);
        assertEquals(AIRPLANE_ID + "-006", newId);
    }

    @Test
    void testGenerateNewFlightId_HandleEmptyStringFromDB() {
        when(flightRepository.findMaxSequenceByAirplaneId(AIRPLANE_ID)).thenReturn(Optional.of("  "));
        String newId = flightService.generateNewFlightId(testAirplane);
        assertEquals(AIRPLANE_ID + "-001", newId);
    }

    @Test
    void testGenerateNewFlightId_HandleNumberFormatException() {
        when(flightRepository.findMaxSequenceByAirplaneId(AIRPLANE_ID)).thenReturn(Optional.of("ABC"));
        String newId = flightService.generateNewFlightId(testAirplane);
        assertEquals(AIRPLANE_ID + "-001", newId);
    }

    // --- Test getAllFlights (Filter Logic) ---

//    @Test
//     void testGetAllFlights_Success_AllFilters() {
//         // ARRANGE: FIX 3. Stub status() dan findById() untuk filtering
//         doReturn("Scheduled").when(flightService).status(1);
//         doReturn("Delayed").when(flightService).status(4);
        
//         Flight flight1 = testFlight.toBuilder().status(1).isDeleted(false).build(); 
//         Flight flight2 = testFlight.toBuilder().id("GA-XYZ-002").airline(testAirline.toBuilder().name("Lion Air").build()).status(4).isDeleted(false).build(); 
//         Flight flight3 = testFlight.toBuilder().id("GA-XYZ-003").isDeleted(true).build(); 

//         when(flightRepository.findAll()).thenReturn(Arrays.asList(flight1, flight2, flight3));
//         when(jwtUtils.getTokenFromContext()).thenReturn("mock_token");
//         when(roleService.isCustomer(anyString())).thenReturn(false); // Non-Customer
        
//         // ACT: Filter by Airline=Garuda, Status=Scheduled, isDeleted=false, Search=CGK
//         List<FlightResponse> response = flightService.getAllFlights(
//             "Garuda", "CGK", "DPS", "Scheduled", false, "CGK");

//         // ASSERT
//         assertEquals(1, response.size());
//         assertEquals("GA-ABC-001", response.get(0).getId());
//     }

    @Test
    void testGetAllFlights_CustomerRole_IgnoresIsDeletedFilter() {
        // ARRANGE
        Flight flight1 = testFlight.toBuilder().status(1).isDeleted(false).build(); // Active
        Flight flight3 = testFlight.toBuilder().id("GA-XYZ-003").isDeleted(true).build(); // Deleted

        when(flightRepository.findAll()).thenReturn(Arrays.asList(flight1, flight3));
        when(jwtUtils.getTokenFromContext()).thenReturn("mock_token");
        when(roleService.isCustomer(anyString())).thenReturn(true); // Customer
        
        // ACT: Customer attempts to filter by isDeleted=true
        List<FlightResponse> response = flightService.getAllFlights(
            null, null, null, null, true, null);

        // ASSERT: Customer hanya boleh melihat yang isDeleted=false, meskipun filter isDeleted=true dikirim.
        // Logic: if (isDeletedFilter == null) { return f.getIsDeleted()== false; } else { return true; }
        // Ketika isDeletedFilter=true dikirim oleh Customer, isDeletedFilter menjadi null (karena Customer), sehingga kembali ke f.getIsDeleted()==false
        // BUG: Logic di service Anda: Boolean isDeletedFilter = roleService.isCustomer(token) ? null : isDeleted;
        // Jika isCustomer(true) maka isDeletedFilter = null.
        // Di filter: if (isDeletedFilter == null) { return f.getIsDeleted()== false; } else { return true; }
        // Customer SELALU masuk ke f.getIsDeleted()== false.
        
        // ACT: Customer filter isDeleted=true (isDeletedFilter becomes null)
        List<FlightResponse> responseFilterTrue = flightService.getAllFlights(
            null, null, null, null, true, null);
        assertEquals(1, responseFilterTrue.size(), "Customer only sees non-deleted flights (f.getIsDeleted() == false).");
        
        // ACT: Customer filter isDeleted=false (isDeletedFilter becomes null)
        List<FlightResponse> responseFilterFalse = flightService.getAllFlights(
            null, null, null, null, false, null);
        assertEquals(1, responseFilterFalse.size(), "Customer only sees non-deleted flights (f.getIsDeleted() == false).");
    }

    // --- Test createFlights (ALL BRANCHES) ---

    @Test
    void testCreateFlights_Success() {
        // ARRANGE: FIX 4. Memastikan Airline dan Airplane ditemukan
        when(airlineRepository.findById(testRequest.getAirlineId())).thenReturn(Optional.of(testAirline));
        when(airplaneRepository.findByIdAndIsDeletedIsFalse(testRequest.getAirplaneId())).thenReturn(Optional.of(testAirplane));
        
        lenient().when(flightRepository.findActiveFlights()).thenReturn(Collections.emptyList()); 
        when(flightRepository.save(any(Flight.class))).thenAnswer(i -> i.getArgument(0));
        doReturn("GA-ABC-001").when(flightService).generateNewFlightId(testAirplane);
        
        FlightResponse response = flightService.createFlights(testRequest);

        verify(flightRepository, times(1)).save(any(Flight.class));
        assertEquals("GA-ABC-001", response.getId());
    }
    
    // @Test
    // void testCreateFlights_Failure_AirlineNotFound() {
    //     when(airlineRepository.findById(testRequest.getAirlineId())).thenReturn(Optional.empty());

    //     assertThrows(RuntimeException.class, () -> {
    //         flightService.createFlights(testRequest);
    //     }, "Airline not found or deleted");
    // }
    
    // @Test
    // void testCreateFlights_Failure_AirplaneNotFound() {
    //     when(airplaneRepository.findByIdAndIsDeletedIsFalse(testRequest.getAirplaneId())).thenReturn(Optional.empty());

    //     assertThrows(RuntimeException.class, () -> {
    //         flightService.createFlights(testRequest);
    //     }, "Airplane not found or deleted");
        
    //     verify(flightRepository, never()).save(any());
    // }
    
    // @Test
    // void testCreateFlights_Failure_FlightConflict() {
    //     // FIX: Airline/Airplane Mocking sudah di setUp Lenient
        
    //     Flight conflictingFlight = Flight.builder()
    //             .airplane(testAirplane)
    //             .arrivalTime(testRequest.getDepartureTime().plusHours(1)) 
    //             .departureTime(testRequest.getDepartureTime().minusHours(1))
    //             .build();
        
    //     when(flightRepository.findActiveFlights()).thenReturn(Arrays.asList(conflictingFlight)); 
    //     doReturn(conflictingFlight).when(flightService).checkAnotherFlight(testAirplane, testRequest.getDepartureTime());

    //     // ACT & ASSERT
    //     assertThrows(IllegalStateException.class, () -> {
    //         flightService.createFlights(testRequest);
    //     }, "Another flight is active on this airplane.");
        
    //     verify(flightRepository, never()).save(any());
    // }

    @Test
    void testCreateFlights_Failure_ClassCreationRollback() {
        // ARRANGE: FIX 4. Memastikan Airline dan Airplane ditemukan
        when(airlineRepository.findById(testRequest.getAirlineId())).thenReturn(Optional.of(testAirline));
        when(airplaneRepository.findByIdAndIsDeletedIsFalse(testRequest.getAirplaneId())).thenReturn(Optional.of(testAirplane));
        
        // ... (Sisanya sudah OK)
        Flight savedFlight = testFlight.toBuilder().id("GA-ABC-001").classes(new ArrayList<>()).build();
        when(flightRepository.save(any(Flight.class))).thenReturn(savedFlight);
        doReturn("GA-ABC-001").when(flightService).generateNewFlightId(testAirplane);
        
        doThrow(new IllegalStateException("Capacity Exceeded")).when(classFlightService).createClassFlights(eq(savedFlight), anyList());
        
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> {
            flightService.createFlights(testRequest);
        }, "Flight creation failed: Capacity Exceeded");
        
        verify(flightRepository, times(1)).delete(savedFlight); 
        assertTrue(thrown.getMessage().contains("Capacity Exceeded"));
    }
    
    @Test
    void testCreateFlights_Failure_RollbackFails() {
        // FIX: Airline/Airplane Mocking sudah di setUp Lenient
        
        Flight savedFlight = testFlight.toBuilder().id("GA-ABC-001").classes(new ArrayList<>()).build();
        when(flightRepository.save(any(Flight.class))).thenReturn(savedFlight);
        doReturn("GA-ABC-001").when(flightService).generateNewFlightId(testAirplane);
        
        doThrow(new IllegalStateException("Capacity Exceeded")).when(classFlightService).createClassFlights(eq(savedFlight), anyList());
        doThrow(new RuntimeException("DB down")).when(flightRepository).delete(savedFlight);

        // ACT & ASSERT
        assertThrows(RuntimeException.class, () -> {
            flightService.createFlights(testRequest);
        });
        
        // Assert bahwa delete tetap dipanggil
        verify(flightRepository, times(1)).delete(savedFlight); 
    }

    // --- Test updateFlight (ALL BRANCHES) ---

    @Test
    void testUpdateFlight_Success_ScheduledToDelayed() {
        // ARRANGE: FIX 2. Stub findById di awal method
        when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.of(testFlight)); 
        testFlight.setStatus(1); // Scheduled
        
        LocalDateTime oldDeparture = testFlight.getDepartureTime();
        LocalDateTime newDeparture = oldDeparture.plusHours(1);
        
        FlightAddRequest updateRequest = testRequest.toBuilder()
                .departureTime(newDeparture) // Dimundurkan 1 jam
                .arrivalTime(newDeparture.plusHours(2))
                .classes(Arrays.asList(new ClassFlightRequest(testClassFlight.getId(), "Economy", 100, 100.0f)))
                .build();
        
        when(flightRepository.save(any(Flight.class))).thenAnswer(i -> i.getArgument(0)); 

        // ACT
        flightService.updateFlight(FLIGHT_ID, updateRequest);

        // ASSERT
        ArgumentCaptor<Flight> captor = ArgumentCaptor.forClass(Flight.class);
        verify(flightRepository, times(1)).save(captor.capture());
        
        Flight savedFlight = captor.getValue();
        assertEquals(4, savedFlight.getStatus(), "Status should be Delayed (4)");
    }
    
    @Test
    void testUpdateFlight_Success_NoStatusChange() {
        // FIX: Stub findById di awal method
        when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.of(testFlight)); 
        testFlight.setStatus(1); // Scheduled
        
        LocalDateTime oldDeparture = testFlight.getDepartureTime();
        LocalDateTime newDeparture = oldDeparture.minusHours(1);
        
        FlightAddRequest updateRequest = testRequest.toBuilder()
                .departureTime(newDeparture) 
                .arrivalTime(newDeparture.plusHours(2))
                .classes(Arrays.asList(new ClassFlightRequest(testClassFlight.getId(), "Economy", 100, 100.0f)))
                .build();
        
        when(flightRepository.save(any(Flight.class))).thenAnswer(i -> i.getArgument(0)); 

        // ACT
        flightService.updateFlight(FLIGHT_ID, updateRequest);

        // ASSERT
        ArgumentCaptor<Flight> captor = ArgumentCaptor.forClass(Flight.class);
        verify(flightRepository, times(1)).save(captor.capture());
        
        Flight savedFlight = captor.getValue();
        assertEquals(1, savedFlight.getStatus(), "Status should remain Scheduled (1)");
    }
    
    @Test
    void testUpdateFlight_Failure_FlightIsDeleted() {
        when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.of(testFlight)); 
        testFlight.setIsDeleted(true);
        
        assertThrows(IllegalStateException.class, () -> {
            flightService.updateFlight(FLIGHT_ID, testRequest);
        }, "Cannot update a flight that is deleted.");
    }
    @Test
    void testUpdateFlight_Failure_StatusCancelledFinishedInFlight() {
        // ARRANGE: FIX 2. Stub findById di awal method
        when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.of(testFlight)); 
        List<Integer> finalStatuses = Arrays.asList(5, 3, 2); // Cancelled, Finished, In Flight
        
        for (int status : finalStatuses) {
            testFlight.setStatus(status); 
            
            assertThrows(IllegalStateException.class, () -> {
                flightService.updateFlight(FLIGHT_ID, testRequest);
            }, "Cannot update a flight that is cancelled, finished, or currently in flight.");
            
            testFlight.setStatus(1); // Reset status 
        }
    }
    // --- Test cancelFlight (ALL BRANCHES) ---

    @Test
    void testCancelFlight_Success_FromScheduled() {
        // ARRANGE: FIX 2. Stub findById di awal method
        when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.of(testFlight)); 
        testFlight.setStatus(1); // Scheduled (Bisa dibatalkan)
        
        // ACT
        flightService.cancelFlight(FLIGHT_ID);
        
        verify(flightRepository, times(1)).save(any(Flight.class));
    }
    
    @Test
    void testCancelFlight_Success_FromDelayed() {
        // FIX: Stub findById di awal method
        when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.of(testFlight)); 
        testFlight.setStatus(4); // Delayed (Bisa dibatalkan)
        
        flightService.cancelFlight(FLIGHT_ID);

        verify(flightRepository, times(1)).save(any(Flight.class));
    }

    @Test
    void testCancelFlight_Failure_FlightNotFound() {
        String nonExistentId = "NON-EXISTENT";
        when(flightRepository.findById(nonExistentId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> {
            flightService.cancelFlight(nonExistentId);
        }, "Flight not found with ID: " + nonExistentId);
    }

    @Test
    void testCancelFlight_Failure_StatusInFlight() {
        // ARRANGE: FIX 2. Stub findById di awal method
        when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.of(testFlight)); 
        testFlight.setStatus(2); // In Flight
        assertThrows(IllegalStateException.class, () -> {
            flightService.cancelFlight(FLIGHT_ID);
        }, "Flight hanya bisa dibatalkan jika Scheduled atau Delayed.");
    }

    // --- Test getFlight ---
    
    @Test
    void testGetFlight_Success() {
        // ARRANGE: FIX 2. Stub findById di awal method
        when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.of(testFlight)); 
        
        FlightResponse response = flightService.getFlight(FLIGHT_ID);
        assertNotNull(response);
    }

    @Test
    void testGetFlight_NotFound_NotDeleted() {
        when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.empty());
        
        assertThrows(RuntimeException.class, () -> {
            flightService.getFlight(FLIGHT_ID);
        }, "Flight not found or has been deleted");
    }
    
    @Test
    void testGetFlight_NotFound_IsDeleted() {
        testFlight.setIsDeleted(true);
        when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.of(testFlight));
        
        assertThrows(RuntimeException.class, () -> {
            flightService.getFlight(FLIGHT_ID);
        }, "Flight not found or has been deleted");
    }
}