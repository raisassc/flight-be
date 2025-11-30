package apap.ti._5.flight_2306165755_be.restdto.request;

import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

public class FlightAddRequestTest {

    private final LocalDateTime NOW = LocalDateTime.now();
    private final LocalDateTime FUTURE = NOW.plusHours(2);
    private final LocalDateTime PAST = NOW.minusHours(2);

    // ======================================================================
    // Test Lombok Functionality (Smoke Test)
    // ======================================================================
    
    @Test
    void testLombokAnnotations() {
        // Test NoArgsConstructor
        FlightAddRequest request = new FlightAddRequest();
        assertNotNull(request);

        // Test Builder and Getters
        FlightAddRequest builtRequest = FlightAddRequest.builder()
                .airlineId("GA")
                .airplaneId("A123")
                .baggageAllowance(20)
                .build();
        
        assertEquals("GA", builtRequest.getAirlineId());
        assertEquals(20, builtRequest.getBaggageAllowance());
    }

    // ======================================================================
    // Test Custom Validation: isAirportDifferent()
    // Logic: Origin and Destination must NOT be the same.
    // ======================================================================
    
    @Test
    void testIsAirportDifferent_Success_DifferentAirports() {
        // Arrange
        FlightAddRequest request = FlightAddRequest.builder()
                .originAirport("CGK")
                .destinationAirport("DPS")
                .build();

        // Assert
        assertTrue(request.isAirportDifferent(), "Origin (CGK) dan Destination (DPS) harus berbeda.");
    }

    @Test
    void testIsAirportDifferent_Success_NullInput() {
        // Arrange: Origin null (Validation @NotNull sudah menangani ini, tapi method ini harus return true)
        FlightAddRequest request1 = FlightAddRequest.builder()
                .originAirport(null)
                .destinationAirport("DPS")
                .build();

        // Arrange: Destination null
        FlightAddRequest request2 = FlightAddRequest.builder()
                .originAirport("CGK")
                .destinationAirport(null)
                .build();
        
        // Assert: Sesuai logika di kode Anda, return true jika salah satu null
        assertTrue(request1.isAirportDifferent(), "Harus true jika Origin null.");
        assertTrue(request2.isAirportDifferent(), "Harus true jika Destination null.");
    }

    @Test
    void testIsAirportDifferent_Failure_SameAirports() {
        // Arrange: Sama persis
        FlightAddRequest request1 = FlightAddRequest.builder()
                .originAirport("CGK")
                .destinationAirport("CGK")
                .build();
        
        // Arrange: Sama tapi beda casing (harus false karena menggunakan equalsIgnoreCase)
        FlightAddRequest request2 = FlightAddRequest.builder()
                .originAirport("cgk")
                .destinationAirport("CGK")
                .build();

        // Assert
        assertFalse(request1.isAirportDifferent(), "Sama persis (CGK/CGK) harus invalid.");
        assertFalse(request2.isAirportDifferent(), "Sama tapi beda casing (cgk/CGK) harus invalid.");
    }


    // ======================================================================
    // Test Custom Validation: isTimeValid()
    // Logic: Departure Time must be before Arrival Time.
    // ======================================================================

    @Test
    void testIsTimeValid_Success_DepartureBeforeArrival() {
        // Arrange
        FlightAddRequest request = FlightAddRequest.builder()
                .departureTime(NOW)
                .arrivalTime(FUTURE) // FUTURE > NOW
                .build();

        // Assert
        assertTrue(request.isTimeValid(), "Departure harus sebelum Arrival.");
    }
    
    @Test
    void testIsTimeValid_Success_NullInput() {
        // Arrange: Departure null
        FlightAddRequest request1 = FlightAddRequest.builder()
                .departureTime(null)
                .arrivalTime(FUTURE)
                .build();

        // Arrange: Arrival null
        FlightAddRequest request2 = FlightAddRequest.builder()
                .departureTime(NOW)
                .arrivalTime(null)
                .build();
        
        // Assert: Sesuai logika di kode Anda, return true jika salah satu null
        assertTrue(request1.isTimeValid(), "Harus true jika Departure null.");
        assertTrue(request2.isTimeValid(), "Harus true jika Arrival null.");
    }

    @Test
    void testIsTimeValid_Failure_ArrivalBeforeDeparture() {
        // Arrange: Departure di masa depan (NOW), Arrival di masa lalu (PAST)
        FlightAddRequest request = FlightAddRequest.builder()
                .departureTime(NOW)
                .arrivalTime(PAST)
                .build();

        // Assert
        assertFalse(request.isTimeValid(), "Arrival tidak boleh sebelum Departure.");
    }
    
    @Test
    void testIsTimeValid_Failure_TimesAreEqual() {
        // Arrange: Departure sama dengan Arrival
        FlightAddRequest request = FlightAddRequest.builder()
                .departureTime(NOW)
                .arrivalTime(NOW)
                .build();

        // Assert
        assertFalse(request.isTimeValid(), "Departure dan Arrival tidak boleh sama.");
    }
}