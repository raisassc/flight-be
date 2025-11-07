package apap.ti._5.flight_2306165755_be.restservice;

import apap.ti._5.flight_2306165755_be.model.ClassFlight;
import apap.ti._5.flight_2306165755_be.model.Passenger;
import apap.ti._5.flight_2306165755_be.model.Seat;
import apap.ti._5.flight_2306165755_be.restdto.response.SeatResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
public class SeatServiceTest {

    @InjectMocks
    private SeatService seatService;

    private Seat baseSeat;
    private ClassFlight testClassFlight;
    private Passenger testPassenger;
    private final Integer CF_ID = 10;
    private final UUID P_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        testClassFlight = ClassFlight.builder().id(CF_ID).build();
        testPassenger = Passenger.builder().id(P_ID).build();

        baseSeat = Seat.builder()
                .id(100)
                .seatCode("A01")
                .classFlight(testClassFlight)
                .isBooked(true)
                .passenger(testPassenger)
                .build();
    }

    // --- Test convertToResponse ---

    @Test
    void testConvertToResponse_FullyBooked() {
        // Arrange: Seat sudah di-setup sebagai BOOKED di BeforeEach
        
        // Act
        SeatResponse response = seatService.convertToResponse(baseSeat);

        // Assert
        assertEquals(baseSeat.getId(), response.getId());
        assertEquals(CF_ID, response.getClassFlightId());
        assertEquals(P_ID, response.getPassengerId());
        assertTrue(response.getIsBooked());
        assertEquals("BOOKED", response.getBookingStatus());
    }

    @Test
    void testConvertToResponse_Available() {
        // Arrange
        baseSeat.setIsBooked(false); // Status AVAILABLE
        baseSeat.setPassenger(null); // Tidak ada penumpang terikat

        // Act
        SeatResponse response = seatService.convertToResponse(baseSeat);

        // Assert
        assertFalse(response.getIsBooked());
        assertNull(response.getPassengerId());
        assertEquals("AVAILABLE", response.getBookingStatus());
    }

    @Test
    void testConvertToResponse_NullClassFlight() {
        // Arrange: Menguji null check pada classFlight
        baseSeat.setClassFlight(null);

        // Act
        SeatResponse response = seatService.convertToResponse(baseSeat);

        // Assert
        assertNull(response.getClassFlightId());
        // Memastikan field lain tetap benar
        assertEquals(P_ID, response.getPassengerId());
    }

    @Test
    void testConvertToResponse_NullPassenger() {
        // Arrange: Menguji null check pada passenger
        baseSeat.setPassenger(null);
        baseSeat.setIsBooked(false); // Asumsi kursi tersedia

        // Act
        SeatResponse response = seatService.convertToResponse(baseSeat);

        // Assert
        assertNull(response.getPassengerId());
        assertEquals("AVAILABLE", response.getBookingStatus());
        assertEquals(CF_ID, response.getClassFlightId());
    }
    
    @Test
    void testConvertToResponse_IsBookedIsNull() {
        // Arrange: Menguji null check pada isBooked (Jika isBooked null, dianggap AVAILABLE)
        baseSeat.setIsBooked(null);
        baseSeat.setPassenger(null); 

        // Act
        SeatResponse response = seatService.convertToResponse(baseSeat);

        // Assert
        assertNull(response.getIsBooked()); // Field isBooked di response adalah Boolean
        assertEquals("AVAILABLE", response.getBookingStatus()); // Default ke AVAILABLE
    }
}