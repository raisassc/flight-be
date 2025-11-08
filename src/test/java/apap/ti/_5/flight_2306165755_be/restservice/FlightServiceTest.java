package apap.ti._5.flight_2306165755_be.restservice;

import apap.ti._5.flight_2306165755_be.model.*;
import apap.ti._5.flight_2306165755_be.repository.*;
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

    // Gunakan Spy untuk menguji generateNewFlightId, calculateDurationString, dan status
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
                .facilities("Wi-Fi")
                .status(1).isDeleted(false) // Scheduled
                .classes(new ArrayList<>(Arrays.asList(testClassFlight)))
                .build();

        testClassFlight.setFlight(testFlight);

        testRequest = FlightAddRequest.builder()
                .airlineId("GA").airplaneId(AIRPLANE_ID)
                .departureTime(FIXED_NOW.plusHours(5))
                .arrivalTime(FIXED_NOW.plusHours(7))
                .originAirport("CGK").destinationAirport("DPS")
                .terminal("T3").gate("G11").baggageAllowance(25)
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
            assertEquals(2, flightCaptor.getValue().getStatus()); // In Flight
        }
    }

    @Test
    void testUpdateStatus_InFlightToFinished() {
        try (MockedStatic<LocalDateTime> mocked = Mockito.mockStatic(LocalDateTime.class)) {
            LocalDateTime arrival = FIXED_NOW.minusHours(1);
            testFlight.setDepartureTime(FIXED_NOW.minusHours(3));
            testFlight.setArrivalTime(arrival);
            testFlight.setStatus(2); // In Flight
            
            mocked.when(LocalDateTime::now).thenReturn(FIXED_NOW); 

            flightService.updateStatus(Arrays.asList(testFlight));

            ArgumentCaptor<Flight> flightCaptor = ArgumentCaptor.forClass(Flight.class);
            verify(flightRepository, times(1)).save(flightCaptor.capture());
            assertEquals(3, flightCaptor.getValue().getStatus()); // Finished
        }
    }
    
    @Test
    void testUpdateStatus_NoChangeNeeded() {
        try (MockedStatic<LocalDateTime> mocked = Mockito.mockStatic(LocalDateTime.class)) {
            testFlight.setDepartureTime(FIXED_NOW.plusHours(1));
            testFlight.setArrivalTime(FIXED_NOW.plusHours(3));
            mocked.when(LocalDateTime::now).thenReturn(FIXED_NOW); 

            flightService.updateStatus(Arrays.asList(testFlight));

            verify(flightRepository, never()).save(any(Flight.class));
        }
    }

    // --- Test activeFlights ---

    @Test
    void testActiveFlights_Success() {
        when(flightRepository.findActiveFlights()).thenReturn(Arrays.asList(testFlight, testFlight));
        assertEquals(2, flightService.activeFlights());
    }

    // --- Test calculateDurationString (ALL BRANCHES) ---

    @Test
    void testCalculateDurationString_ValidDuration() {
        // 2 hours, 30 minutes
        LocalDateTime dep = FIXED_NOW;
        LocalDateTime arr = FIXED_NOW.plusHours(2).plusMinutes(30);
        assertEquals("2h 30m", flightService.calculateDurationString(dep, arr));
    }
    
    @Test
    void testCalculateDurationString_InvalidDeparture() {
        assertEquals("Invalid Time", flightService.calculateDurationString(null, FIXED_NOW));
    }

    @Test
    void testCalculateDurationString_InvalidArrival() {
        assertEquals("Invalid Time", flightService.calculateDurationString(FIXED_NOW, null));
    }

    @Test
    void testCalculateDurationString_ArrivalBeforeDeparture() {
        LocalDateTime dep = FIXED_NOW.plusHours(1);
        LocalDateTime arr = FIXED_NOW;
        assertEquals("Invalid Time", flightService.calculateDurationString(dep, arr));
    }
    
    // --- Test status (ALL BRANCHES) ---
    
    @Test
    void testStatus_Scheduled() {
        assertEquals("Scheduled", flightService.status(1));
    }

    @Test
    void testStatus_InFlight() {
        assertEquals("In Flight", flightService.status(2));
    }

    @Test
    void testStatus_Finished() {
        assertEquals("Finished", flightService.status(3));
    }

    @Test
    void testStatus_Delayed() {
        assertEquals("Delayed", flightService.status(4));
    }

    @Test
    void testStatus_Cancelled() {
        assertEquals("Cancelled", flightService.status(5));
    }

    @Test
    void testStatus_Unknown() {
        assertNull(flightService.status(99));
    }

    // --- Test convertToResponse ---

    @Test
    void testConvertToResponse_Success() {
        // Mock method-method yang dipanggil di dalam convertToResponse
        ClassFlightResponse cfResponse = new ClassFlightResponse();
        when(classFlightService.convertToResponse(any(ClassFlight.class))).thenReturn(cfResponse);
        doReturn("2h 0m").when(flightService).calculateDurationString(any(), any());
        doReturn("Scheduled").when(flightService).status(anyInt());

        FlightResponse response = flightService.convertToResponse(testFlight);

        assertNotNull(response);
        assertEquals(FLIGHT_ID, response.getId());
        assertEquals("Garuda", response.getAirline());
        assertEquals(AIRPLANE_ID, response.getAirplane());
        assertEquals("Scheduled", response.getStatus());
        assertEquals(1, response.getClasses().size());
        assertEquals("2h 0m", response.getDuration());
    }

    @Test
    void testConvertToResponse_NullFlight() {
        assertNull(flightService.convertToResponse(null));
    }

    // --- Test checkAnotherFlight (ALL BRANCHES) ---

    @Test
    void testCheckAnotherFlight_ConflictFound() {
        // ARRANGE: Old flight tiba 16:00. New departure jam 15:00. 
        // 16:00 isAfter 15:00 -> TRUE (KONFLIK)
        Flight conflictingFlight = Flight.builder()
                .airplane(testAirplane)
                .arrivalTime(testRequest.getDepartureTime().plusHours(1)) // 16:00
                .build();
        
        when(flightRepository.findActiveFlights()).thenReturn(Arrays.asList(conflictingFlight));
        
        LocalDateTime newDeparture = testRequest.getDepartureTime(); // 15:00 (FIXED_NOW.plusHours(5))

        Flight result = flightService.checkAnotherFlight(testAirplane, newDeparture);

        assertNotNull(result, "Should return conflicting flight because arrival (16:00) is after new departure (15:00).");
        assertEquals(conflictingFlight, result);
    }
    
    @Test
    void testCheckAnotherFlight_NoConflict_ArrivalBeforeNewDeparture() {
        // ARRANGE: Old flight tiba jam 14:00. New flight departs jam 15:00.
        // 14:00 isAfter 15:00 -> FALSE (TIDAK KONFLIK)
        Flight nonConflictingFlight = Flight.builder()
                .airplane(testAirplane)
                .arrivalTime(testRequest.getDepartureTime().minusHours(1)) // 14:00
                .build();
        
        when(flightRepository.findActiveFlights()).thenReturn(Arrays.asList(nonConflictingFlight));
        
        LocalDateTime newDeparture = testRequest.getDepartureTime(); // 15:00

        Flight result = flightService.checkAnotherFlight(testAirplane, newDeparture);

        assertNull(result, "Should return null because old arrival (14:00) is before new departure (15:00).");
    }

    @Test
    void testCheckAnotherFlight_NoConflict_DifferentAirplane() {
        // ARRANGE: Flight aktif ada, tapi pesawatnya beda
        Flight differentAirplaneFlight = Flight.builder()
                .airplane(Airplane.builder().id("GA-XYZ").build())
                .arrivalTime(FIXED_NOW.plusHours(10)) 
                .build();
        
        when(flightRepository.findActiveFlights()).thenReturn(Arrays.asList(differentAirplaneFlight));
        
        LocalDateTime newDeparture = testRequest.getDepartureTime(); 

        Flight result = flightService.checkAnotherFlight(testAirplane, newDeparture);

        assertNull(result, "Should return null because the flights are on different airplanes.");
    }
    
    @Test
    void testCheckAnotherFlight_NoActiveFlights() {
        // ARRANGE: Tidak ada flight aktif sama sekali
        when(flightRepository.findActiveFlights()).thenReturn(Collections.emptyList());

        Flight result = flightService.checkAnotherFlight(testAirplane, FIXED_NOW);

        assertNull(result, "Should return null if no active flights found.");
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
    void testGenerateNewFlightId_HandleNullSequenceFromDB() {
        // FIX: Gunakan Optional.ofNullable(null) untuk menghindari NPE dari Optional.of()
        when(flightRepository.findMaxSequenceByAirplaneId(AIRPLANE_ID)).thenReturn(Optional.ofNullable(null));
        String newId = flightService.generateNewFlightId(testAirplane);
        assertEquals(AIRPLANE_ID + "-001", newId);
    }

    @Test
    void testGenerateNewFlightId_HandleEmptyStringFromDB() {
        // FIX: Mengetes branch if (sequenceStr != null && !sequenceStr.trim().isEmpty())
        when(flightRepository.findMaxSequenceByAirplaneId(AIRPLANE_ID)).thenReturn(Optional.of("  "));
        String newId = flightService.generateNewFlightId(testAirplane);
        assertEquals(AIRPLANE_ID + "-001", newId);
    }

    @Test
    void testGenerateNewFlightId_HandleNumberFormatException() {
        // FIX: Mengetes branch catch (NumberFormatException e)
        when(flightRepository.findMaxSequenceByAirplaneId(AIRPLANE_ID)).thenReturn(Optional.of("ABC"));
        String newId = flightService.generateNewFlightId(testAirplane);
        assertEquals(AIRPLANE_ID + "-001", newId);
    }

    // --- Test getAllFlights ---

    @Test
    void testGetAllFlights_Success() {
        when(flightRepository.findAll()).thenReturn(Arrays.asList(testFlight));
        // Mock sub-methods
        doNothing().when(flightService).updateStatus(anyList()); 
        doReturn(new FlightResponse()).when(flightService).convertToResponse(any(Flight.class));

        List<FlightResponse> response = flightService.getAllFlights();

        assertEquals(1, response.size());
        verify(flightService, times(1)).updateStatus(anyList());
        verify(flightService, times(1)).convertToResponse(any(Flight.class));
    }

    // --- Test createFlights (ALL BRANCHES) ---

    @Test
    void testCreateFlights_Success() {
        // ARRANGE: checkAnotherFlight harus mengembalikan NULL
        lenient().when(flightRepository.findActiveFlights()).thenReturn(Collections.emptyList()); 
        
        when(airlineRepository.findById(testRequest.getAirlineId())).thenReturn(Optional.of(testAirline));
        when(airplaneRepository.findByIdAndIsDeletedIsFalse(testRequest.getAirplaneId())).thenReturn(Optional.of(testAirplane));
        
        Flight savedFlight = testFlight.toBuilder().id("GA-ABC-001").classes(new ArrayList<>()).build();
        when(flightRepository.save(any(Flight.class))).thenReturn(savedFlight);
        
        // Mock generateNewFlightId
        doReturn("GA-ABC-001").when(flightService).generateNewFlightId(testAirplane);
        
        // Mock createClassFlights (success)
        lenient().when(classFlightService.createClassFlights(eq(savedFlight), anyList())).thenReturn(Collections.emptyList());
        
        // Mock convertToResponse
        FlightResponse mockResponse = FlightResponse.builder().id(savedFlight.getId()).build();
        doReturn(mockResponse).when(flightService).convertToResponse(savedFlight);

        // ACT
        FlightResponse response = flightService.createFlights(testRequest);

        // ASSERT
        verify(flightRepository, times(1)).save(any(Flight.class));
        verify(classFlightService, times(1)).createClassFlights(eq(savedFlight), eq(testRequest.getClasses()));
        assertEquals("GA-ABC-001", response.getId());
    }
    
    @Test
    void testCreateFlights_Failure_AirplaneNotFound() {
        // ARRANGE
        when(airlineRepository.findById(testRequest.getAirlineId())).thenReturn(Optional.of(testAirline));
        when(airplaneRepository.findByIdAndIsDeletedIsFalse(testRequest.getAirplaneId())).thenReturn(Optional.empty());

        // ACT & ASSERT
        assertThrows(RuntimeException.class, () -> {
            flightService.createFlights(testRequest);
        }, "Airplane not found or deleted");
        
        verify(flightRepository, never()).save(any());
    }
    
    @Test
    void testCreateFlights_Failure_FlightConflict() {
        // ARRANGE: checkAnotherFlight harus mengembalikan NON-NULL (KONFLIK).
        Flight conflictingFlight = Flight.builder()
                .airplane(testAirplane)
                .arrivalTime(testRequest.getDepartureTime().plusHours(1)) 
                .build();
        
        when(flightRepository.findActiveFlights()).thenReturn(Arrays.asList(conflictingFlight)); 
        
        when(airlineRepository.findById(testRequest.getAirlineId())).thenReturn(Optional.of(testAirline));
        when(airplaneRepository.findByIdAndIsDeletedIsFalse(testRequest.getAirplaneId())).thenReturn(Optional.of(testAirplane));

        // ACT & ASSERT
        assertThrows(IllegalStateException.class, () -> {
            flightService.createFlights(testRequest);
        }, "Another flight is active on this airplane.");
        
        verify(flightRepository, never()).save(any());
    }

    @Test
    void testCreateFlights_Failure_ClassCreationRollback() {
        // ARRANGE: Flight berhasil disimpan, tapi createClassFlights melempar exception
        lenient().when(flightRepository.findActiveFlights()).thenReturn(Collections.emptyList()); 
        when(airlineRepository.findById(testRequest.getAirlineId())).thenReturn(Optional.of(testAirline));
        when(airplaneRepository.findByIdAndIsDeletedIsFalse(testRequest.getAirplaneId())).thenReturn(Optional.of(testAirplane));
        
        Flight savedFlight = testFlight.toBuilder().id("GA-ABC-001").classes(new ArrayList<>()).build();
        when(flightRepository.save(any(Flight.class))).thenReturn(savedFlight);
        doReturn("GA-ABC-001").when(flightService).generateNewFlightId(testAirplane);
        
        // Mock class creation to fail
        doThrow(new IllegalStateException("Capacity Exceeded")).when(classFlightService).createClassFlights(eq(savedFlight), anyList());
        
        // ACT & ASSERT
        // Assert bahwa RuntimeException dilempar
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> {
            flightService.createFlights(testRequest);
        }, "Flight creation failed: Capacity Exceeded");
        
        // Assert bahwa metode delete dipanggil untuk rollback
        verify(flightRepository, times(1)).delete(savedFlight); 
        // Assert bahwa exception yang dilempar berisi pesan dari class creation
        assertTrue(thrown.getMessage().contains("Capacity Exceeded"));
    }

    // --- Test updateFlight (ALL BRANCHES) ---

    @Test
    void testUpdateFlight_Success_ScheduledToDelayed() {
        // ARRANGE
        testFlight.setStatus(1); // Scheduled
        
        // Permintaan update: departure time DIMUNDURKAN (setelah oldDepartureTime)
        LocalDateTime oldDeparture = testFlight.getDepartureTime();
        LocalDateTime newDeparture = oldDeparture.plusHours(1);
        
        FlightAddRequest updateRequest = testRequest.toBuilder()
                .departureTime(newDeparture) // Dimundurkan 1 jam
                .arrivalTime(newDeparture.plusHours(2))
                .classes(Arrays.asList(new ClassFlightRequest(testClassFlight.getId(), "Economy", 100, 100.0f)))
                .build();
        
        when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.of(testFlight));
        when(flightRepository.save(any(Flight.class))).thenAnswer(i -> i.getArgument(0)); // Simulasikan save
        
        // Mock convertToResponse
        doReturn(new FlightResponse()).when(flightService).convertToResponse(any(Flight.class));

        // ACT
        flightService.updateFlight(FLIGHT_ID, updateRequest);

        // ASSERT
        ArgumentCaptor<Flight> captor = ArgumentCaptor.forClass(Flight.class);
        verify(flightRepository, times(1)).save(captor.capture());
        
        Flight savedFlight = captor.getValue();
        // Cek bahwa status berubah menjadi Delayed (4)
        assertEquals(4, savedFlight.getStatus(), "Status should be Delayed (4)");
        // Cek bahwa update classes dipanggil
        verify(classFlightService, times(1)).updateFlightClasses(eq(FLIGHT_ID), anyList());
        verify(classFlightService, times(1)).createClassFlights(any(), anyList());
    }
    
    @Test
    void testUpdateFlight_Success_NoStatusChange() {
        // ARRANGE
        testFlight.setStatus(1); // Scheduled
        
        // Permintaan update: departure time DIMUNDURKAN/SAMA (sebelum/sama dengan oldDepartureTime)
        LocalDateTime oldDeparture = testFlight.getDepartureTime();
        
        FlightAddRequest updateRequest = testRequest.toBuilder()
                .departureTime(oldDeparture) // Sama
                .arrivalTime(oldDeparture.plusHours(2))
                .classes(Arrays.asList(new ClassFlightRequest(testClassFlight.getId(), "Economy", 100, 100.0f)))
                .build();
        
        when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.of(testFlight));
        when(flightRepository.save(any(Flight.class))).thenAnswer(i -> i.getArgument(0)); 
        doReturn(new FlightResponse()).when(flightService).convertToResponse(any(Flight.class));

        // ACT
        flightService.updateFlight(FLIGHT_ID, updateRequest);

        // ASSERT
        ArgumentCaptor<Flight> captor = ArgumentCaptor.forClass(Flight.class);
        verify(flightRepository, times(1)).save(captor.capture());
        
        Flight savedFlight = captor.getValue();
        // Cek bahwa status tetap Scheduled (1)
        assertEquals(1, savedFlight.getStatus(), "Status should remain Scheduled (1)");
    }
    
    @Test
    void testUpdateFlight_Success_AddNewClass() {
        // ARRANGE: Request memiliki update class (ID not null) dan new class (ID null)
        FlightAddRequest requestWithNewClass = testRequest.toBuilder()
            .classes(Arrays.asList(
                new ClassFlightRequest(testClassFlight.getId(), "Economy", 100, 100.0f), // Update
                new ClassFlightRequest(null, "First", 10, 5000.0f) // New
            )).build();
            
        when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.of(testFlight));
        when(flightRepository.save(any(Flight.class))).thenAnswer(i -> i.getArgument(0));
        doReturn(new FlightResponse()).when(flightService).convertToResponse(any(Flight.class));

        // ACT
        flightService.updateFlight(FLIGHT_ID, requestWithNewClass);

        // ASSERT
        ArgumentCaptor<List> newClassesCaptor = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<List> updateClassesCaptor = ArgumentCaptor.forClass(List.class);
        
        // Memastikan request dipisah dengan benar
        verify(classFlightService, times(1)).createClassFlights(any(Flight.class), newClassesCaptor.capture());
        verify(classFlightService, times(1)).updateFlightClasses(eq(FLIGHT_ID), updateClassesCaptor.capture());
        
        // Cek bahwa listnya benar
        assertEquals(1, newClassesCaptor.getValue().size(), "Should have 1 new class.");
        assertEquals("First", ((ClassFlightRequest) newClassesCaptor.getValue().get(0)).getClassType());
        
        assertEquals(1, updateClassesCaptor.getValue().size(), "Should have 1 update class.");
        assertEquals("Economy", ((ClassFlightRequest) updateClassesCaptor.getValue().get(0)).getClassType());
    }

    @Test
    void testUpdateFlight_Failure_FlightNotFound() {
        // ARRANGE
        when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.empty());

        // ACT & ASSERT
        assertThrows(EntityNotFoundException.class, () -> {
            flightService.updateFlight(FLIGHT_ID, testRequest);
        }, "Flight not found with ID: " + FLIGHT_ID);
    }
    
    @Test
    void testUpdateFlight_Failure_StatusCancelledFinishedInFlight() {
        // ARRANGE
        List<Integer> finalStatuses = Arrays.asList(5, 3, 2); // Cancelled, Finished, In Flight
        
        for (int status : finalStatuses) {
            testFlight.setStatus(status); 
            when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.of(testFlight));

            // ACT & ASSERT
            assertThrows(IllegalStateException.class, () -> {
                flightService.updateFlight(FLIGHT_ID, testRequest);
            }, "Cannot update a flight that is cancelled, finished, or currently in flight.");
            
            // Reset status for next iteration or test
            testFlight.setStatus(1);
        }
    }

    // --- Test cancelFlight (ALL BRANCHES) ---

    @Test
    void testCancelFlight_Success() {
        String flightId = testFlight.getId();
        testFlight.setStatus(1); // Scheduled (Bisa dibatalkan)
        
        when(flightRepository.findById(flightId)).thenReturn(Optional.of(testFlight));
        when(flightRepository.save(any(Flight.class))).thenReturn(testFlight);
        doReturn(new FlightResponse()).when(flightService).convertToResponse(any(Flight.class));
        
        flightService.cancelFlight(flightId);

        ArgumentCaptor<Flight> flightCaptor = ArgumentCaptor.forClass(Flight.class);
        verify(flightRepository, times(1)).save(flightCaptor.capture());
        
        assertEquals(5, flightCaptor.getValue().getStatus()); // Status 5 (Cancelled)
        assertTrue(flightCaptor.getValue().getIsDeleted());
        
        verify(bookingService, times(1)).deleteFlightBooking(flightId);
    }

    @Test
    void testCancelFlight_Failure_FlightNotFound() {
        String flightId = "NON-EXISTENT";
        when(flightRepository.findById(flightId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> {
            flightService.cancelFlight(flightId);
        }, "Flight not found with ID: " + flightId);
    }

    @Test
    void testCancelFlight_Failure_StatusCancelledOrFinished() {
        List<Integer> finalStatuses = Arrays.asList(5, 3); // Cancelled, Finished
        
        for (int status : finalStatuses) {
            testFlight.setStatus(status); 
            when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.of(testFlight));

            assertThrows(IllegalStateException.class, () -> {
                flightService.cancelFlight(FLIGHT_ID);
            }, "Penerbangan ini tidak dapat dibatalkan.");
            
            // Reset status
            testFlight.setStatus(1);
        }
    }

    // --- Test getFlight ---
    
    @Test
    void testGetFlight_Success() {
        when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.of(testFlight));
        doReturn(new FlightResponse()).when(flightService).convertToResponse(any(Flight.class));
        
        FlightResponse response = flightService.getFlight(FLIGHT_ID);
        
        assertNotNull(response);
        verify(flightService, times(1)).convertToResponse(testFlight);
    }

    @Test
    void testGetFlight_NotFound() {
        when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.empty());
        
        FlightResponse response = flightService.getFlight(FLIGHT_ID);
        
        assertNull(response);
        verify(flightService, times(1)).convertToResponse(null); // convertToResponse(null) dipanggil
    }
}