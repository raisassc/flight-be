package apap.ti._5.flight_2306165755_be.restcontroller;

import apap.ti._5.flight_2306165755_be.restdto.response.BaseResponse;
import apap.ti._5.flight_2306165755_be.restservice.AirlineService;
import apap.ti._5.flight_2306165755_be.restservice.BookingService;
import apap.ti._5.flight_2306165755_be.restservice.FlightService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class HomeControllerTest {

    @Mock
    private FlightService flightService;
    @Mock
    private AirlineService airlineService;
    @Mock
    private BookingService bookingService;

    @InjectMocks
    private HomeController homeController;

    // --- Test GET /api/home ---

    @Test
    void testGetHome_Success() {
        // Arrange
        final int ACTIVE_FLIGHTS = 15;
        final int TODAY_BOOKINGS = 200;
        final int ACTIVE_AIRLINES = 5;

        when(flightService.activeFlightsToday()).thenReturn(ACTIVE_FLIGHTS);
        when(bookingService.todaysBooking()).thenReturn(TODAY_BOOKINGS);
        when(airlineService.numberOfAirlines()).thenReturn(ACTIVE_AIRLINES);

        // Act
        ResponseEntity<BaseResponse<Map<String, Integer>>> responseEntity =
                homeController.getHome();

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        BaseResponse<Map<String, Integer>> body = responseEntity.getBody();
        
        assertEquals(ACTIVE_FLIGHTS, body.getData().get("Active Flights"));
        assertEquals(TODAY_BOOKINGS, body.getData().get("today's booking"));
        assertEquals(ACTIVE_AIRLINES, body.getData().get("Active Airlines"));
        assertEquals("Get all data successfully", body.getMessage());
    }
}