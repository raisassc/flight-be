package apap.ti._5.flight_2306165755_be.restservice;

import apap.ti._5.flight_2306165755_be.model.Airline;
import apap.ti._5.flight_2306165755_be.model.Airplane;
import apap.ti._5.flight_2306165755_be.model.ClassFlight;
import apap.ti._5.flight_2306165755_be.model.Flight;
import apap.ti._5.flight_2306165755_be.repository.AirlineRepository;
import apap.ti._5.flight_2306165755_be.repository.AirplaneRepository;
import apap.ti._5.flight_2306165755_be.repository.FlightRepository;
import apap.ti._5.flight_2306165755_be.restdto.request.ClassFlightRequest;
import apap.ti._5.flight_2306165755_be.restdto.request.FlightAddRequest;
import apap.ti._5.flight_2306165755_be.restdto.response.ClassFlightResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.FlightResponse;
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

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class FlightServiceTest {

    @Mock
    private FlightRepository flightRepository;
    @Mock
    private AirlineRepository airlineRepository;
    @Mock
    private AirplaneRepository airplaneRepository;
    @Mock
    private ClassFlightService classFlightService;
    @Mock
    private BookingService bookingService;

    @InjectMocks
    private FlightService flightService;

    private Airline testAirline;
    private Airplane testAirplane;
    private Flight testFlight;
    private FlightAddRequest testRequest;
    private ClassFlight testClassFlight;
    private final LocalDateTime FIXED_NOW = LocalDateTime.of(2025, 11, 7, 10, 0, 0);

    @BeforeEach
    void setUp() {
        testAirline = Airline.builder().id("GA").name("Garuda").build();
        testAirplane = Airplane.builder().id("GA-ABC").seatCapacity(150).isDeleted(false).build();

        testClassFlight = ClassFlight.builder()
                .id(1)
                .classType("Economy")
                .flight(null)
                .price(100.0f)
                .seatCapacity(100)
                .availableSeats(90)
                .build();

        // Mengubah List menjadi ArrayList agar dapat dimodifikasi di testUpdateFlight
        testFlight = Flight.builder()
                .id("GA-ABC-001")
                .airline(testAirline)
                .airplane(testAirplane)
                .originAirportCode("CGK")
                .destinationAirportCode("DPS")
                .departureTime(FIXED_NOW.plusHours(1))
                .arrivalTime(FIXED_NOW.plusHours(3))
                .terminal("T3")
                .gate("G10")
                .baggageAllowance(20)
                .facilities("Wi-Fi")
                .status(1) // Scheduled
                .isDeleted(false)
                .classes(new ArrayList<>(Arrays.asList(testClassFlight)))
                .build();

        testClassFlight.setFlight(testFlight);

        testRequest = FlightAddRequest.builder()
                .airlineId("GA")
                .airplaneId("GA-ABC")
                .departureTime(FIXED_NOW.plusHours(5))
                .arrivalTime(FIXED_NOW.plusHours(7))
                .originAirport("CGK")
                .destinationAirport("DPS")
                .terminal("T3")
                .gate("G11")
                .baggageAllowance(25)
                .facilities(Arrays.asList("Wi-Fi", "Meal"))
                .classes(Arrays.asList(new ClassFlightRequest(null, "Business", 20, 500.0f)))
                .build();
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

            ArgumentCaptor<Flight> flightCaptor = ArgumentCaptor.forClass(Flight.class);
            verify(flightRepository, times(1)).save(flightCaptor.capture());
            assertEquals(2, flightCaptor.getValue().getStatus()); 
        }
    }

    @Test
    void testUpdateStatus_InFlightToFinished() {
        try (MockedStatic<LocalDateTime> mocked = Mockito.mockStatic(LocalDateTime.class)) {
            LocalDateTime arrival = FIXED_NOW.minusHours(1);
            testFlight.setDepartureTime(FIXED_NOW.minusHours(3));
            testFlight.setArrivalTime(arrival);
            testFlight.setStatus(2); 
            
            mocked.when(LocalDateTime::now).thenReturn(FIXED_NOW); 

            flightService.updateStatus(Arrays.asList(testFlight));

            ArgumentCaptor<Flight> flightCaptor = ArgumentCaptor.forClass(Flight.class);
            verify(flightRepository, times(1)).save(flightCaptor.capture());
            assertEquals(3, flightCaptor.getValue().getStatus()); 
        }
    }
    
    @Test
    void testUpdateStatus_NoChangeNeeded() {
        // Current time is before departure
        try (MockedStatic<LocalDateTime> mocked = Mockito.mockStatic(LocalDateTime.class)) {
            testFlight.setDepartureTime(FIXED_NOW.plusHours(1));
            testFlight.setArrivalTime(FIXED_NOW.plusHours(3));
            mocked.when(LocalDateTime::now).thenReturn(FIXED_NOW); 

            flightService.updateStatus(Arrays.asList(testFlight));

            // Assert: save tidak dipanggil
            verify(flightRepository, never()).save(any(Flight.class));
        }
    }

    // --- Test activeFlights ---

    @Test
    void testActiveFlights_Success() {
        List<Flight> activeFlights = Arrays.asList(testFlight, new Flight());
        when(flightRepository.findActiveFlights()).thenReturn(activeFlights);

        int result = flightService.activeFlights();

        assertEquals(2, result);
    }
    
    // --- Test calculateDurationString (ALL BRANCHES) ---
    
    @Test
    void testCalculateDurationString_ValidDuration() {
        LocalDateTime dep = LocalDateTime.of(2025, 1, 1, 10, 0);
        LocalDateTime arr = LocalDateTime.of(2025, 1, 1, 12, 45); 
        
        String result = flightService.calculateDurationString(dep, arr);
        
        assertEquals("2h 45m", result);
    }

    @Test
    void testCalculateDurationString_InvalidTime_ArrivalBeforeDeparture() {
        LocalDateTime dep = LocalDateTime.of(2025, 1, 1, 12, 0);
        LocalDateTime arr = LocalDateTime.of(2025, 1, 1, 10, 0);
        
        String result = flightService.calculateDurationString(dep, arr);
        
        assertEquals("Invalid Time", result);
    }

    @Test
    void testCalculateDurationString_InvalidTime_Null() {
        String result = flightService.calculateDurationString(null, null);
        assertEquals("Invalid Time", result);
    }


    // --- Test status (Helper) ---

    @Test
    void testStatus_Scheduled() {
        assertEquals("Scheduled", flightService.status(1));
    }
    
    @Test
    void testStatus_Unknown() {
        assertNull(flightService.status(99));
    }
    
    // --- Test convertToResponse (ALL BRANCHES) ---

    @Test
    void testConvertToResponse_Success() {
        when(classFlightService.convertToResponse(any(ClassFlight.class)))
            .thenReturn(new ClassFlightResponse());
        
        FlightResponse response = flightService.convertToResponse(testFlight);

        assertEquals("2h 0m", response.getDuration()); 
        assertEquals("Scheduled", response.getStatus()); 
    }
    
    @Test
    void testConvertToResponse_NullFlight() {
        FlightResponse response = flightService.convertToResponse(null);
        assertNull(response);
    }
    
    // --- Test checkAnotherFlight (ALL BRANCHES) ---

    @Test
    void testCheckAnotherFlight_ConflictFound() {
        Flight conflictingFlight = Flight.builder()
                .airplane(testAirplane)
                .arrivalTime(FIXED_NOW.plusHours(2))
                .build();
        
        List<Flight> activeFlights = Arrays.asList(conflictingFlight);
        when(flightRepository.findActiveFlights()).thenReturn(activeFlights);
        
        LocalDateTime newDeparture = FIXED_NOW.plusHours(1);

        Flight result = flightService.checkAnotherFlight(testAirplane, newDeparture);

        assertNotNull(result);
    }
    
    @Test
    void testCheckAnotherFlight_NoConflict_ArrivalBeforeNewDeparture() {
        // Old flight arrives 1 hour ago
        Flight nonConflictingFlight = Flight.builder()
                .airplane(testAirplane)
                .arrivalTime(FIXED_NOW.minusHours(1))
                .build();
        
        List<Flight> activeFlights = Arrays.asList(nonConflictingFlight);
        when(flightRepository.findActiveFlights()).thenReturn(activeFlights);
        
        LocalDateTime newDeparture = FIXED_NOW.plusHours(1); // New flight departs 1 hour from now

        Flight result = flightService.checkAnotherFlight(testAirplane, newDeparture);

        assertNull(result);
    }
    
    // --- Test generateNewFlightId (ALL BRANCHES) ---
    
    @Test
    void testGenerateNewFlightId_FirstSequence() {
        testAirplane.setId("GA-XYZ");
        when(flightRepository.findMaxSequenceByAirplaneId("GA-XYZ")).thenReturn(Optional.empty());

        String newId = flightService.generateNewFlightId(testAirplane);

        assertEquals("GA-XYZ-001", newId);
    }
    
    @Test
    void testGenerateNewFlightId_NextSequence() {
        testAirplane.setId("GA-XYZ");
        lenient().when(flightRepository.findMaxSequenceByAirplaneId("GA-XYZ")).thenReturn(Optional.of("015"));

        String newId = flightService.generateNewFlightId(testAirplane);

        assertEquals("GA-XYZ-016", newId);
    }
    
    @Test
    void testGenerateNewFlightId_HandleNonNumericSequence() {
        // Test branch 'catch (NumberFormatException e)'
        testAirplane.setId("GA-XYZ");
        lenient().when(flightRepository.findMaxSequenceByAirplaneId("GA-XYZ")).thenReturn(Optional.of("ABC"));

        String newId = flightService.generateNewFlightId(testAirplane);

        assertEquals("GA-XYZ-001", newId); // Harus reset ke 001
    }


    // --- Test createFlights (ALL BRANCHES) ---

    @Test
    void testCreateFlights_Success() {
        // ARRANGE
        lenient().when(flightRepository.findMaxSequenceByAirplaneId(testAirplane.getId())).thenReturn(Optional.of("000"));
        lenient().when(airlineRepository.findById(testRequest.getAirlineId())).thenReturn(Optional.of(testAirline));
        lenient().when(airplaneRepository.findByIdAndIsDeletedIsFalse(testRequest.getAirplaneId())).thenReturn(Optional.of(testAirplane));
        lenient().when(flightRepository.findActiveFlights()).thenReturn(Collections.emptyList()); 
        
        lenient().when(flightRepository.save(any(Flight.class))).thenAnswer(i -> {
            Flight savedFlight = i.getArgument(0);
            savedFlight.setId("GA-ABC-001");
            return savedFlight;
        });
        lenient().when(classFlightService.createClassFlights(any(Flight.class), anyList()))
                .thenReturn(Collections.emptyList());
        lenient().when(classFlightService.convertToResponse(any(ClassFlight.class)))
                .thenReturn(new ClassFlightResponse());

        // ACT
        flightService.createFlights(testRequest);

        // ASSERT
        verify(classFlightService, times(1)).createClassFlights(any(Flight.class), eq(testRequest.getClasses()));
    }
    
    @Test
    void testCreateFlights_Failure_AirplaneNotFound() {
        // Arrange
        lenient().when(airlineRepository.findById(testRequest.getAirlineId())).thenReturn(Optional.of(testAirline));
        lenient().when(airplaneRepository.findByIdAndIsDeletedIsFalse(testRequest.getAirplaneId())).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(RuntimeException.class, () -> {
            flightService.createFlights(testRequest);
        }, "Airplane not found or deleted");
    }

    @Test
    void testCreateFlights_Failure_FlightConflict() {
        // Arrange
        lenient().when(airlineRepository.findById(testRequest.getAirlineId())).thenReturn(Optional.of(testAirline));
        lenient().when(airplaneRepository.findByIdAndIsDeletedIsFalse(testRequest.getAirplaneId())).thenReturn(Optional.of(testAirplane));
        
        Flight conflictingFlight = Flight.builder()
                .airplane(testAirplane)
                .airline(testAirline) 
                .arrivalTime(testRequest.getDepartureTime().plusHours(1)).build();
        when(flightRepository.findActiveFlights()).thenReturn(Arrays.asList(conflictingFlight)); 

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> {
            flightService.createFlights(testRequest);
        }, "Another flight is active on this airplane.");
        verify(flightRepository, never()).save(any());
    }

    @Test
    void testCreateFlights_Failure_ClassCreationFails_TriggersRollback() {
        // Arrange (Setup sukses sampai save flight pertama)
        lenient().when(airlineRepository.findById(testRequest.getAirlineId())).thenReturn(Optional.of(testAirline));
        lenient().when(airplaneRepository.findByIdAndIsDeletedIsFalse(testRequest.getAirplaneId())).thenReturn(Optional.of(testAirplane));
        lenient().when(flightRepository.findActiveFlights()).thenReturn(Collections.emptyList()); 
        
        Flight savedFlight = testFlight.toBuilder().id("TEMP-FLIGHT").build();
        lenient().when(flightRepository.save(any(Flight.class))).thenReturn(savedFlight);

        // Mock class creation to throw exception (triggers rollback logic)
        doThrow(new RuntimeException("Class creation failed"))
            .when(classFlightService).createClassFlights(eq(savedFlight), anyList());

        // Act & Assert
        assertThrows(RuntimeException.class, () -> {
            flightService.createFlights(testRequest);
        }, "Flight creation failed: Class creation failed");
        
        // Assert: Rollback (delete) dipanggil
        verify(flightRepository, times(1)).delete(savedFlight);
    }
    
    // --- Test updateFlight (ALL BRANCHES) ---

    @Test
    void testUpdateFlight_Success_ScheduledToDelayed() {
        // ARRANGE
        String flightId = testFlight.getId();
        LocalDateTime oldDeparture = testFlight.getDepartureTime();
        testFlight.setStatus(1); 
        
        testRequest.setDepartureTime(oldDeparture.plusMinutes(1)); // Departure is later
        testRequest.setArrivalTime(oldDeparture.plusMinutes(121));
        testRequest.setClasses(Collections.emptyList()); 
        
        lenient().when(flightRepository.findById(flightId)).thenReturn(Optional.of(testFlight));
        lenient().when(flightRepository.save(any(Flight.class))).thenReturn(testFlight);
        lenient().when(classFlightService.convertToResponse(any(ClassFlight.class))).thenReturn(new ClassFlightResponse());
        
        // ACT
        flightService.updateFlight(flightId, testRequest);

        // ASSERT
        ArgumentCaptor<Flight> flightCaptor = ArgumentCaptor.forClass(Flight.class);
        verify(flightRepository, times(1)).save(flightCaptor.capture());
        
        assertEquals(4, flightCaptor.getValue().getStatus()); // Status 4: Delayed
        verify(classFlightService, times(1)).updateFlightClasses(eq(flightId), anyList());
    }
    
    @Test
    void testUpdateFlight_Failure_FlightNotFound() {
        // Arrange
        when(flightRepository.findById("NON-EXISTENT")).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(EntityNotFoundException.class, () -> {
            flightService.updateFlight("NON-EXISTENT", testRequest);
        }, "Flight not found with ID");
    }

    @Test
    void testUpdateFlight_Failure_CancelledFlight() {
        // Arrange
        testFlight.setStatus(5); // Status 5: Cancelled
        when(flightRepository.findById(testFlight.getId())).thenReturn(Optional.of(testFlight));

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> {
            flightService.updateFlight(testFlight.getId(), testRequest);
        }, "Cannot update a flight that is cancelled, finished, or currently in flight.");
    }
    
    // --- Test cancelFlight (ALL BRANCHES) ---

    @Test
    void testCancelFlight_Success() {
        String flightId = testFlight.getId();
        testFlight.setStatus(1); // Scheduled
        
        when(flightRepository.findById(flightId)).thenReturn(Optional.of(testFlight));
        when(flightRepository.save(any(Flight.class))).thenReturn(testFlight);
        
        // Act
        flightService.cancelFlight(flightId);

        // Assert
        ArgumentCaptor<Flight> flightCaptor = ArgumentCaptor.forClass(Flight.class);
        verify(flightRepository, times(1)).save(flightCaptor.capture());
        
        assertEquals(5, flightCaptor.getValue().getStatus()); 
        assertTrue(flightCaptor.getValue().getIsDeleted());
        
        verify(classFlightService, times(1)).unbookAllSeats(flightId);
        verify(bookingService, times(1)).deleteFlightBooking(flightId);
    }
    
    @Test
    void testCancelFlight_Failure_AlreadyFinished() {
        // Arrange
        testFlight.setStatus(3); // Finished
        when(flightRepository.findById(testFlight.getId())).thenReturn(Optional.of(testFlight));

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> {
            flightService.cancelFlight(testFlight.getId());
        }, "Penerbangan ini tidak dapat dibatalkan.");
    }
    
    // --- Test getFlight ---
    
    @Test
    void testGetFlight_NotFound() {
        when(flightRepository.findById("NON-EXISTENT")).thenReturn(Optional.empty());
        FlightResponse result = flightService.getFlight("NON-EXISTENT");
        assertNull(result);
    }
    
    @Test
    void testGetFlight_Found() {
        // Arrange
        when(flightRepository.findById(testFlight.getId())).thenReturn(Optional.of(testFlight));
        when(classFlightService.convertToResponse(any(ClassFlight.class))).thenReturn(new ClassFlightResponse());

        // Act
        FlightResponse result = flightService.getFlight(testFlight.getId());

        // Assert
        assertNotNull(result);
        assertEquals(testFlight.getId(), result.getId());
    }
}