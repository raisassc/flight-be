package apap.ti._5.flight_2306165755_be.restcontroller;

import apap.ti._5.flight_2306165755_be.restdto.request.FlightAddRequest;
import apap.ti._5.flight_2306165755_be.restdto.response.BaseResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.FlightReminderResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.FlightResponse;
import apap.ti._5.flight_2306165755_be.restservice.FlightReminderService;
import apap.ti._5.flight_2306165755_be.restservice.FlightService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class FlightControllerTest {

    @Mock
    private FlightService flightService;

    @Mock
    private FlightReminderService flightReminderService; // Tambahan mock untuk reminder

    @Mock
    private BindingResult bindingResult;

    @InjectMocks
    private FlightController flightController;

    private FlightResponse validResponse;
    private FlightAddRequest validRequest;
    private final String FLIGHT_ID = "GA-123-001";
    private final UUID CUSTOMER_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        validResponse = FlightResponse.builder()
                .id(FLIGHT_ID)
                .airline("Garuda")
                .status("Scheduled")
                .build();
        
        validRequest = FlightAddRequest.builder()
                .airlineId("GA")
                .airplaneId("GA-123")
                .departureTime(LocalDateTime.now().plusHours(1))
                .arrivalTime(LocalDateTime.now().plusHours(3))
                .facilities(Collections.emptyList())
                .classes(Collections.emptyList())
                .build();
    }

    // ----------------------------------------------------------------------------------
    // --- 1. GET /api/flights/all ---
    // ----------------------------------------------------------------------------------

    @Test
    void testGetAllFlights_Success_NoFilters() {
        // Arrange
        List<FlightResponse> mockList = Arrays.asList(validResponse);
        // Stubbing untuk service.getAllFlights tanpa parameter
        when(flightService.getAllFlights(any(), any(), any(), any(), any(), any())).thenReturn(mockList);

        // Act
        ResponseEntity<BaseResponse<List<FlightResponse>>> responseEntity =
                flightController.getAllFlights(null, null, null, null, null, null);

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals(1, responseEntity.getBody().getData().size());
        verify(flightService, times(1)).getAllFlights(null, null, null, null, null, null);
    }
    
    @Test
    void testGetAllFlights_Success_WithFilters() {
        // Arrange
        List<FlightResponse> mockList = Arrays.asList(validResponse);
        when(flightService.getAllFlights(eq("Garuda"), eq("CGK"), eq("DPS"), eq("Scheduled"), eq(false), eq("GA"))).thenReturn(mockList);

        // Act
        ResponseEntity<BaseResponse<List<FlightResponse>>> responseEntity =
                flightController.getAllFlights("Garuda", "CGK", "DPS", "Scheduled", false, "GA");

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals(1, responseEntity.getBody().getData().size());
    }
    
    // ----------------------------------------------------------------------------------
    // --- 2. GET /api/flights/{id} ---
    // ----------------------------------------------------------------------------------

    @Test
    void testGetFlight_Found() {
        // Arrange
        when(flightService.getFlight(FLIGHT_ID)).thenReturn(validResponse);

        // Act
        ResponseEntity<BaseResponse<FlightResponse>> responseEntity =
                flightController.getFlight(FLIGHT_ID);

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals(FLIGHT_ID, responseEntity.getBody().getData().getId());
    }

    @Test
    void testGetFlight_NotFound_ReturnsBadRequest() {
        // Arrange
        // Ketika service mengembalikan null (sesuai if(flight==null) di controller)
        when(flightService.getFlight(anyString())).thenReturn(null);

        // Act
        ResponseEntity<BaseResponse<FlightResponse>> responseEntity =
                flightController.getFlight("NON-EXISTENT");

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, responseEntity.getStatusCode());
        assertEquals("Tidak ada penerbangan yang ditemukan", responseEntity.getBody().getMessage());
    }

    // ----------------------------------------------------------------------------------
    // --- 3. POST /api/flights/create ---
    // ----------------------------------------------------------------------------------

    @Test
    void testCreateFlight_Success_ReturnsCreated() {
        // Arrange
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(flightService.createFlights(validRequest)).thenReturn(validResponse);

        // Act
        ResponseEntity<BaseResponse<FlightResponse>> responseEntity =
                flightController.createAirplane(validRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.CREATED, responseEntity.getStatusCode());
        assertEquals("Data Flight berhasil dibuat", responseEntity.getBody().getMessage());
    }

    @Test
    void testCreateFlight_Failure_BindingResultError_Returns400() {
        // Arrange (Validation Errors)
        when(bindingResult.hasFieldErrors()).thenReturn(true);
        FieldError error = new FieldError("flightRequest", "departureTime", "Departure time cannot be null.");
        when(bindingResult.getFieldErrors()).thenReturn(Arrays.asList(error));

        // Act
        ResponseEntity<BaseResponse<FlightResponse>> responseEntity =
                flightController.createAirplane(validRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, responseEntity.getStatusCode());
        assertTrue(responseEntity.getBody().getMessage().contains("Departure time cannot be null."));
    }


    @Test
    void testCreateFlight_Failure_ServiceReturnsNull_Returns500() {
        // Arrange
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(flightService.createFlights(validRequest)).thenReturn(null);

        // Act
        ResponseEntity<BaseResponse<FlightResponse>> responseEntity =
                flightController.createAirplane(validRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, responseEntity.getStatusCode());
        assertEquals("Flight gagal dibuat", responseEntity.getBody().getMessage());
    }

    // ----------------------------------------------------------------------------------
    // --- 4. PUT /api/flights/{id}/update ---
    // ----------------------------------------------------------------------------------

    @Test
    void testUpdateFlight_Success_ReturnsOk() {
        // Arrange
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(flightService.updateFlight(eq(FLIGHT_ID), any(FlightAddRequest.class))).thenReturn(validResponse);

        // Act
        ResponseEntity<BaseResponse<FlightResponse>> responseEntity =
                flightController.updateFlightMetadata(FLIGHT_ID, validRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals("Flight metadata updated successfully", responseEntity.getBody().getMessage());
    }

    @Test
    void testUpdateFlight_Failure_BindingResultError_Returns400() {
        // Arrange (Validation Errors)
        when(bindingResult.hasFieldErrors()).thenReturn(true);
        when(bindingResult.getFieldErrors()).thenReturn(Arrays.asList(new FieldError("f", "id", "ID required.")));
        
        // Act
        ResponseEntity<BaseResponse<FlightResponse>> responseEntity =
                flightController.updateFlightMetadata(FLIGHT_ID, validRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, responseEntity.getStatusCode());
        assertTrue(responseEntity.getBody().getMessage().contains("ID required."));
    }

    @Test
    void testUpdateFlight_Failure_IllegalState_Returns400() {
        // Arrange (Controller menangkap IllegalStateException -> 400)
        String errorMessage = "Cannot update a flight that is cancelled.";
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(flightService.updateFlight(eq(FLIGHT_ID), any(FlightAddRequest.class)))
                .thenThrow(new IllegalStateException(errorMessage));

        // Act
        ResponseEntity<BaseResponse<FlightResponse>> responseEntity =
                flightController.updateFlightMetadata(FLIGHT_ID, validRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, responseEntity.getStatusCode());
        assertEquals(errorMessage, responseEntity.getBody().getMessage());
    }
    
    @Test
    void testUpdateFlight_Failure_NotFound_Returns404() {
        // Arrange (Controller menangkap EntityNotFoundException -> 404)
        String errorMessage = "Flight not found with ID.";
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(flightService.updateFlight(eq(FLIGHT_ID), any(FlightAddRequest.class)))
                .thenThrow(new EntityNotFoundException(errorMessage));

        // Act
        ResponseEntity<BaseResponse<FlightResponse>> responseEntity =
                flightController.updateFlightMetadata(FLIGHT_ID, validRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, responseEntity.getStatusCode());
        assertEquals(errorMessage, responseEntity.getBody().getMessage());
    }

    // ----------------------------------------------------------------------------------
    // --- 5. DELETE /api/flights/{id}/delete ---
    // ----------------------------------------------------------------------------------

    @Test
    void testDeactivateFlights_Success_ReturnsOk() {
        // Arrange
        when(flightService.cancelFlight(FLIGHT_ID)).thenReturn(validResponse);

        // Act
        ResponseEntity<BaseResponse<FlightResponse>> responseEntity =
                flightController.deactiveFlights(FLIGHT_ID);

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals("Flight successfully cancelled/deactivated.", responseEntity.getBody().getMessage());
    }
    
    @Test
    void testDeactivateFlights_Failure_IllegalState_Returns400() {
        // Arrange (Controller menangkap IllegalStateException -> 400)
        String errorMessage = "Penerbangan ini tidak dapat dibatalkan.";
        when(flightService.cancelFlight(anyString())).thenThrow(new IllegalStateException(errorMessage));

        // Act
        ResponseEntity<BaseResponse<FlightResponse>> responseEntity =
                flightController.deactiveFlights(FLIGHT_ID);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, responseEntity.getStatusCode());
        assertEquals(errorMessage, responseEntity.getBody().getMessage());
    }
    
    @Test
    void testDeactivateFlights_Failure_NotFound_Returns404() {
        // Arrange (Controller menangkap EntityNotFoundException -> 404)
        String errorMessage = "Flight not found with ID.";
        when(flightService.cancelFlight(anyString())).thenThrow(new EntityNotFoundException(errorMessage));

        // Act
        ResponseEntity<BaseResponse<FlightResponse>> responseEntity =
                flightController.deactiveFlights(FLIGHT_ID);

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, responseEntity.getStatusCode());
        assertEquals(errorMessage, responseEntity.getBody().getMessage());
    }
    
    // ----------------------------------------------------------------------------------
    // --- 6. GET /api/flights/reminder ---
    // ----------------------------------------------------------------------------------
    
    @Test
    void testGetFlightReminder_Success_ReturnsData() {
        // Arrange
        FlightReminderResponse reminder = FlightReminderResponse.builder()
                .flightNumber(FLIGHT_ID) 
                .airline("Garuda")
                .status("Scheduled")
                .build();
        List<FlightReminderResponse> mockList = Arrays.asList(reminder);
        when(flightReminderService.getFlightReminders(eq(60), eq(CUSTOMER_ID))).thenReturn(mockList);

        // Act
        ResponseEntity<?> responseEntity =
                flightController.getFlightReminder(60, CUSTOMER_ID);

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        // Memastikan respons adalah List<FlightReminderResponse>
        assertTrue(responseEntity.getBody() instanceof List);
        List<?> responseBody = (List<?>) responseEntity.getBody();
        assertFalse(responseBody.isEmpty());
    }

    @Test
    void testGetFlightReminder_Success_NoFlightsFound() {
        // Arrange
        when(flightReminderService.getFlightReminders(eq(30), eq(null))).thenReturn(Collections.emptyList());

        // Act
        ResponseEntity<?> responseEntity =
                flightController.getFlightReminder(30, null);

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        // Memastikan respons adalah Map<String, Object> untuk pesan "No upcoming flights found."
        assertTrue(responseEntity.getBody() instanceof Map);
        Map<?, ?> responseBody = (Map<?, ?>) responseEntity.getBody();
        assertEquals("No upcoming flights found.", responseBody.get("message"));
    }
}