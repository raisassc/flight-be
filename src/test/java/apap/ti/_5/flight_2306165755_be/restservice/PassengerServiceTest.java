package apap.ti._5.flight_2306165755_be.restservice;

import apap.ti._5.flight_2306165755_be.model.ClassFlight;
import apap.ti._5.flight_2306165755_be.model.Flight;
import apap.ti._5.flight_2306165755_be.model.Passenger;
import apap.ti._5.flight_2306165755_be.model.Seat;
import apap.ti._5.flight_2306165755_be.repository.PassengerRepository;
import apap.ti._5.flight_2306165755_be.repository.SeatRepository;
import apap.ti._5.flight_2306165755_be.restdto.request.PassengerRequest;
import apap.ti._5.flight_2306165755_be.restdto.response.PassengerResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.SeatResponse;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PassengerServiceTest {

    @Mock
    private SeatService seatService;
    @Mock
    private PassengerRepository passengerRepository;
    @Mock
    private SeatRepository seatRepository;

    @InjectMocks
    private PassengerService passengerService;

    private Passenger testPassenger;
    private Flight testFlight;
    private ClassFlight testClassFlight;
    private Seat existingSeat;
    private final UUID P_ID = UUID.randomUUID();
    private final Integer SEAT_ID_OLD = 101;
    private final Integer SEAT_ID_NEW = 102;

    @BeforeEach
    void setUp() {
        testFlight = Flight.builder().id("GA-101").build();
        testClassFlight = ClassFlight.builder().flight(testFlight).build();

        testPassenger = Passenger.builder()
                .id(P_ID)
                .fullname("Budi Santoso")
                .gender(1)
                .birthDate(LocalDate.of(1990, 5, 10))
                .idPassport("IDP12345")
                .seatList(Collections.emptyList())
                .build();
        
        // Existing seat (sudah dipesan oleh penumpang)
        existingSeat = Seat.builder()
                .id(SEAT_ID_OLD)
                .seatCode("E10A")
                .classFlight(testClassFlight)
                .passenger(testPassenger)
                .isBooked(true)
                .build();
        
        testPassenger.setSeatList(Arrays.asList(existingSeat));
    }

    // --- Test convertToResponse ---

    @Test
    void testConvertToResponse_Success() {
        // Arrange
        SeatResponse mockSeatResponse = SeatResponse.builder().seatCode("E10A").build();
        when(seatService.convertToResponse(existingSeat)).thenReturn(mockSeatResponse);

        // Act
        PassengerResponse response = passengerService.convertToResponse(testPassenger);

        // Assert
        assertEquals(P_ID, response.getId());
        assertEquals("Budi Santoso", response.getFullname());
        assertEquals(1, response.getSeatList().size());
        assertEquals("E10A", response.getSeatList().get(0).getSeatCode());
    }

    // --- Test getAllPassangers ---

    @Test
    void testGetAllPassangers_Success() {
        // Arrange
        List<Passenger> mockList = Arrays.asList(testPassenger);
        when(passengerRepository.findAll()).thenReturn(mockList);
        when(seatService.convertToResponse(any(Seat.class))).thenReturn(new SeatResponse());

        // Act
        List<PassengerResponse> result = passengerService.getAllPassangers();

        // Assert
        assertFalse(result.isEmpty());
        assertEquals(1, result.size());
    }

    @Test
    void testGetAllPassangers_EmptyList() {
        // Arrange
        when(passengerRepository.findAll()).thenReturn(Collections.emptyList());

        // Act
        List<PassengerResponse> result = passengerService.getAllPassangers();

        // Assert
        assertTrue(result.isEmpty());
    }

    // --- Test unbookAllSeatsForFlight ---

    @Test
    void testUnbookAllSeatsForFlight_Success() {
        // Arrange
        Seat seatToUnbook = Seat.builder().id(20).passenger(testPassenger).classFlight(testClassFlight).isBooked(true).build();
        List<Seat> seats = Arrays.asList(seatToUnbook);
        
        when(seatRepository.findByPassengerAndClassFlight_Flight(testPassenger, testFlight)).thenReturn(seats);

        // Act
        passengerService.unbookAllSeatsForFlight(testPassenger, testFlight);

        // Assert
        ArgumentCaptor<Seat> captor = ArgumentCaptor.forClass(Seat.class);
        verify(seatRepository, times(1)).save(captor.capture());
        
        Seat savedSeat = captor.getValue();
        assertNull(savedSeat.getPassenger());
        assertFalse(savedSeat.getIsBooked());
        verify(seatRepository, times(1)).findByPassengerAndClassFlight_Flight(testPassenger, testFlight);
    }
    
    @Test
    void testUnbookAllSeatsForFlight_NoSeatsFound() {
        // Arrange
        when(seatRepository.findByPassengerAndClassFlight_Flight(testPassenger, testFlight)).thenReturn(Collections.emptyList());

        // Act
        passengerService.unbookAllSeatsForFlight(testPassenger, testFlight);

        // Assert
        verify(seatRepository, never()).save(any(Seat.class));
    }

    // --- Test updateSeatAssignment ---

    @Test
    void testUpdateSeatAssignment_Success_UnbookOldAndAssignNew() {
        // Arrange
        Seat newSeat = Seat.builder()
                .id(SEAT_ID_NEW)
                .seatCode("F1A")
                .classFlight(testClassFlight) // Flight Context sama
                .isBooked(false) // Seat tersedia
                .build();
        
        PassengerRequest request = PassengerRequest.builder()
                .id(P_ID)
                .seatId(SEAT_ID_NEW)
                .build();

        // Mock Find
        when(passengerRepository.findById(P_ID)).thenReturn(Optional.of(testPassenger));
        when(seatRepository.findById(SEAT_ID_NEW)).thenReturn(Optional.of(newSeat));
        
        // Mock Old Seat Check: Asumsi penumpang ini punya existingSeat di flight ini
        when(seatRepository.findByPassengerAndClassFlight_Flight(testPassenger, testFlight)).thenReturn(Arrays.asList(existingSeat));

        // Act
        passengerService.updateSeatAssignment(Arrays.asList(request));

        // Assert
        // 1. Verifikasi old seat di-unbook/direset
        verify(seatRepository, times(1)).save(existingSeat); 
        assertNull(existingSeat.getPassenger());
        assertFalse(existingSeat.getIsBooked());
        
        // 2. Verifikasi new seat di-assign dan di-save
        verify(seatRepository, times(1)).save(newSeat); 
        assertEquals(testPassenger, newSeat.getPassenger());
        assertTrue(newSeat.getIsBooked());
        
        // Total save: 2 kali (1 untuk oldSeat, 1 untuk newSeat)
        verify(seatRepository, times(2)).save(any(Seat.class));
    }

    @Test
    void testUpdateSeatAssignment_Success_NoExistingSeat() {
        // Arrange: Passenger tidak punya kursi di flight ini
        testPassenger.setSeatList(Collections.emptyList());
        
        Seat newSeat = Seat.builder().id(SEAT_ID_NEW).classFlight(testClassFlight).isBooked(false).build();
        PassengerRequest request = PassengerRequest.builder().id(P_ID).seatId(SEAT_ID_NEW).build();

        when(passengerRepository.findById(P_ID)).thenReturn(Optional.of(testPassenger));
        when(seatRepository.findById(SEAT_ID_NEW)).thenReturn(Optional.of(newSeat));
        when(seatRepository.findByPassengerAndClassFlight_Flight(testPassenger, testFlight)).thenReturn(Collections.emptyList()); // Tidak ada kursi lama

        // Act
        passengerService.updateSeatAssignment(Arrays.asList(request));

        // Assert
        // Total save: 1 kali (hanya untuk newSeat)
        verify(seatRepository, times(1)).save(newSeat); 
        assertEquals(testPassenger, newSeat.getPassenger());
    }

    @Test
    void testUpdateSeatAssignment_Failure_SeatAlreadyBooked() {
        // Arrange
        Seat newSeat = Seat.builder().id(SEAT_ID_NEW).classFlight(testClassFlight).isBooked(true).build(); // Sudah booked
        PassengerRequest request = PassengerRequest.builder().id(P_ID).seatId(SEAT_ID_NEW).build();

        when(passengerRepository.findById(P_ID)).thenReturn(Optional.of(testPassenger));
        when(seatRepository.findById(SEAT_ID_NEW)).thenReturn(Optional.of(newSeat));

        // Act & Assert
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            passengerService.updateSeatAssignment(Arrays.asList(request));
        });
        
        assertTrue(exception.getMessage().contains("is already booked"));
        verify(seatRepository, never()).save(any(Seat.class)); // Pastikan tidak ada save
    }

    @Test
    void testUpdateSeatAssignment_Failure_PassengerNotFound() {
        // Arrange
        UUID nonExistentId = UUID.randomUUID();
        PassengerRequest request = PassengerRequest.builder().id(nonExistentId).seatId(SEAT_ID_NEW).build();

        when(passengerRepository.findById(nonExistentId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(EntityNotFoundException.class, () -> {
            passengerService.updateSeatAssignment(Arrays.asList(request));
        }, "Passenger not found");
    }

    @Test
    void testUpdateSeatAssignment_Failure_SeatIdIsNull() {
        // Arrange
        PassengerRequest request = PassengerRequest.builder().id(P_ID).seatId(null).build();
        when(passengerRepository.findById(P_ID)).thenReturn(Optional.of(testPassenger));

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> {
            passengerService.updateSeatAssignment(Arrays.asList(request));
        }, "New seat ID must be provided");
    }
}