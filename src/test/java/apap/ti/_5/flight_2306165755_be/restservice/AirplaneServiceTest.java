package apap.ti._5.flight_2306165755_be.restservice;

import apap.ti._5.flight_2306165755_be.model.Airline;
import apap.ti._5.flight_2306165755_be.model.Airplane;
import apap.ti._5.flight_2306165755_be.model.Flight;
import apap.ti._5.flight_2306165755_be.repository.AirlineRepository;
import apap.ti._5.flight_2306165755_be.repository.AirplaneRepository;
import apap.ti._5.flight_2306165755_be.repository.FlightRepository;
import apap.ti._5.flight_2306165755_be.restdto.request.AirplaneRequest;
import apap.ti._5.flight_2306165755_be.restdto.response.AirplaneResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AirplaneServiceTest {

    @Mock
    private AirplaneRepository airplaneRepository;

    @Mock
    private AirlineRepository airlineRepository;

    @Mock
    private FlightRepository flightRepository;

    @InjectMocks
    private AirplaneService airplaneService;

    private Airline testAirline;
    private Airplane testAirplane;
    private AirplaneRequest testRequest;
    private LocalDateTime fixedDateTime;

    @BeforeEach
    void setUp() {
        fixedDateTime = LocalDateTime.of(2025, 1, 1, 10, 0);

        testAirline = Airline.builder()
                .id("GA")
                .name("Garuda Indonesia")
                .build();

        testAirplane = Airplane.builder()
                .id("GA-ABC")
                .airline(testAirline)
                .model("Boeing 737")
                .seatCapacity(150)
                .manufactureYear(2020)
                .isDeleted(false)
                .createdAt(fixedDateTime)
                .updatedAt(fixedDateTime)
                .build();

        testRequest = new AirplaneRequest(
                "GA",
                "Airbus A320",
                180,
                2022
        );

        // Mock generate3Letters agar konsisten untuk pengujian
        // Karena generate3Letters menggunakan ThreadLocalRandom, kita akan mem-mock behavior-nya secara spesifik
        // Namun, karena generate3Letters adalah method private/final/static yang sulit dimock, kita akan mengabaikan
        // bagian random string-nya dan hanya memastikan ID dibuat dengan benar di createAirplane.
        // Untuk tujuan pengujian, kita berasumsi generate3Letters bekerja sebagaimana mestinya.
    }

    // --- Test getStatus ---

    @Test
    void testGetStatus_IsDeletedTrue() {
        // Act
        String result = airplaneService.getStatus(true);
        // Assert
        assertEquals("Cancelled", result);
    }

    @Test
    void testGetStatus_IsDeletedFalse() {
        // Act
        String result = airplaneService.getStatus(false);
        // Assert
        assertEquals("Active", result);
    }

    // --- Test convertToResponse ---

    @Test
    void testConvertToResponse_Success() {
        // Act
        AirplaneResponse response = airplaneService.convertToResponse(testAirplane);

        // Assert
        assertEquals(testAirplane.getId(), response.getId());
        assertEquals(testAirline.getName(), response.getAirline());
        assertEquals(testAirplane.getModel(), response.getModel());
        assertEquals("Active", response.getStatus()); // isDeleted = false
    }

    @Test
    void testConvertToResponse_DeletedAirplane() {
        // Arrange
        testAirplane.setIsDeleted(true);
        // Act
        AirplaneResponse response = airplaneService.convertToResponse(testAirplane);
        // Assert
        assertEquals("Cancelled", response.getStatus()); // isDeleted = true
    }

    // --- Test getAllAirplane ---

    @Test
    void testGetAllAirplane_Success() {
        // Arrange
        List<Airplane> mockList = Arrays.asList(testAirplane);
        when(airplaneRepository.findFilteredAirplanes(any(), any(), any(), any())).thenReturn(mockList);

        // Act
        List<AirplaneResponse> result = airplaneService.getAllAirplane(null, null, null, null);

        // Assert
        assertFalse(result.isEmpty());
        assertEquals(1, result.size());
        assertEquals(testAirplane.getId(), result.get(0).getId());
        verify(airplaneRepository).findFilteredAirplanes(null, null, null, null);
    }

    @Test
    void testGetAllAirplane_NoResult() {
        // Arrange
        when(airplaneRepository.findFilteredAirplanes(any(), any(), any(), any())).thenReturn(Collections.emptyList());

        // Act
        List<AirplaneResponse> result = airplaneService.getAllAirplane(null, null, null, null);

        // Assert
        assertTrue(result.isEmpty());
    }

    // --- Test createAirplane ---

    @Test
    void testCreateAirplane_Success() {
        // Arrange
        when(airlineRepository.findAllById(testRequest.getAirlineId())).thenReturn(testAirline);

        // Mock behavior of save. We capture the argument passed to save.
        ArgumentCaptor<Airplane> airplaneCaptor = ArgumentCaptor.forClass(Airplane.class);

        // Act
        AirplaneResponse result = airplaneService.createAirplane(testRequest);

        // Assert
        verify(airplaneRepository, times(1)).save(airplaneCaptor.capture());
        Airplane savedAirplane = airplaneCaptor.getValue();

        // Check the created airplane's properties
        assertTrue(savedAirplane.getId().startsWith(testAirline.getId() + "-")); // ID format check
        assertEquals(testAirline, savedAirplane.getAirline());
        assertEquals(testRequest.getModel(), savedAirplane.getModel());
        assertEquals(testRequest.getSeatCapacity(), savedAirplane.getSeatCapacity());
        assertFalse(savedAirplane.getIsDeleted());

        // Check the response DTO
        assertEquals(savedAirplane.getId(), result.getId());
        assertEquals("Active", result.getStatus());
    }

    // --- Test deactivateAirplane (Toggle Status) ---

    @Test
    void testDeactivateAirplane_DeactivateSuccess_NoActiveFlights() {
        // Arrange
        String airplaneId = testAirplane.getId();
        when(airplaneRepository.findById(airplaneId)).thenReturn(Optional.of(testAirplane));
        when(flightRepository.findAllByAirplane(testAirplane)).thenReturn(Collections.emptyList()); // No flights at all

        // Assert initial state
        assertFalse(testAirplane.getIsDeleted());

        // Act
        AirplaneResponse result = airplaneService.deactivateAirplane(airplaneId);

        // Assert
        // 1. Airplane is saved with isDeleted=true
        ArgumentCaptor<Airplane> airplaneCaptor = ArgumentCaptor.forClass(Airplane.class);
        verify(airplaneRepository, times(1)).save(airplaneCaptor.capture());
        assertTrue(airplaneCaptor.getValue().getIsDeleted());
        // 2. Response status is "Cancelled"
        assertEquals("Cancelled", result.getStatus());
        // 3. Flight check was performed
        verify(flightRepository, times(1)).findAllByAirplane(testAirplane);
    }

    @Test
    void testDeactivateAirplane_ReactivateSuccess_CurrentlyDeleted() {
        // Arrange
        testAirplane.setIsDeleted(true); // Initial state: Deleted/Cancelled
        String airplaneId = testAirplane.getId();
        when(airplaneRepository.findById(airplaneId)).thenReturn(Optional.of(testAirplane));

        // Act
        AirplaneResponse result = airplaneService.deactivateAirplane(airplaneId);

        // Assert
        // 1. Airplane is saved with isDeleted=false
        ArgumentCaptor<Airplane> airplaneCaptor = ArgumentCaptor.forClass(Airplane.class);
        verify(airplaneRepository, times(1)).save(airplaneCaptor.capture());
        assertFalse(airplaneCaptor.getValue().getIsDeleted());
        // 2. Response status is "Active"
        assertEquals("Active", result.getStatus());
        // 3. Flight check was NOT performed (since it was already deleted)
        verify(flightRepository, never()).findAllByAirplane(any());
    }

    @Test
    void testDeactivateAirplane_DeactivateFailure_ActiveFlightsExist() {
        // Arrange
        String airplaneId = testAirplane.getId();
        when(airplaneRepository.findById(airplaneId)).thenReturn(Optional.of(testAirplane));

        // Create an active flight (status 1 or 2)
        Flight activeFlight = Flight.builder().status(1).build();
        List<Flight> flights = Arrays.asList(activeFlight);
        when(flightRepository.findAllByAirplane(testAirplane)).thenReturn(flights);

        // Assert initial state
        assertFalse(testAirplane.getIsDeleted());

        // Act & Assert Exception
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            airplaneService.deactivateAirplane(airplaneId);
        });

        // Assert
        // 1. Check exception message
        assertTrue(exception.getMessage().contains("Cannot deactivate airplane. There are 1 active flight(s) scheduled for this airplane."));
        // 2. Airplane was NOT saved (status should remain the same)
        verify(airplaneRepository, never()).save(any());
        // 3. isDeleted flag of the model object should be unchanged
        assertFalse(testAirplane.getIsDeleted());
    }

    @Test
    void testDeactivateAirplane_DeactivateSuccess_OnlyInactiveFlightsExist() {
        // Arrange
        String airplaneId = testAirplane.getId();
        when(airplaneRepository.findById(airplaneId)).thenReturn(Optional.of(testAirplane));

        // Create only inactive/completed flights (status != 1 or 2)
        Flight completedFlight = Flight.builder().status(3).build();
        Flight cancelledFlight = Flight.builder().status(0).build();
        List<Flight> flights = Arrays.asList(completedFlight, cancelledFlight);
        when(flightRepository.findAllByAirplane(testAirplane)).thenReturn(flights);

        // Act
        AirplaneResponse result = airplaneService.deactivateAirplane(airplaneId);

        // Assert
        // 1. Airplane is saved with isDeleted=true
        ArgumentCaptor<Airplane> airplaneCaptor = ArgumentCaptor.forClass(Airplane.class);
        verify(airplaneRepository, times(1)).save(airplaneCaptor.capture());
        assertTrue(airplaneCaptor.getValue().getIsDeleted());
        // 2. Response status is "Cancelled"
        assertEquals("Cancelled", result.getStatus());
    }

    @Test
    void testDeactivateAirplane_AirplaneNotFound() {
        // Arrange
        String nonExistentId = "NON-EXISTENT";
        when(airplaneRepository.findById(nonExistentId)).thenReturn(Optional.empty());

        // Act & Assert Exception
        NoSuchElementException exception = assertThrows(NoSuchElementException.class, () -> {
            airplaneService.deactivateAirplane(nonExistentId);
        });

        // Assert
        assertEquals("Airplane with ID " + nonExistentId + " not found.", exception.getMessage());
        verify(flightRepository, never()).findAllByAirplane(any());
        verify(airplaneRepository, never()).save(any());
    }
}