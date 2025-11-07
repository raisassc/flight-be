package apap.ti._5.flight_2306165755_be.restcontroller;

import apap.ti._5.flight_2306165755_be.restdto.request.AirplaneRequest;
import apap.ti._5.flight_2306165755_be.restdto.response.AirplaneResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.BaseResponse;
import apap.ti._5.flight_2306165755_be.restservice.AirplaneService;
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

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AirplaneControllerTest {

    @Mock
    private AirplaneService airplaneService;

    @Mock
    private BindingResult bindingResult;

    @InjectMocks
    private AirplaneController airplaneController;

    private AirplaneRequest validRequest;
    private AirplaneResponse validResponse;
    private final String AIRPLANE_ID = "GA-123";

    @BeforeEach
    void setUp() {
        validRequest = AirplaneRequest.builder()
                .airlineId("GA").model("737").seatCapacity(150).manufactureYear(2020)
                .build();
        
        validResponse = AirplaneResponse.builder()
                .id(AIRPLANE_ID).airline("Garuda").model("737").status("Active")
                .build();
    }

    // --- Test GET /api/airplane ---

    @Test
    void testGetAllAirplane_Success_WithFilters() {
        // Arrange
        List<AirplaneResponse> mockList = Arrays.asList(validResponse);
        // Memastikan service dipanggil dengan argumen yang benar
        when(airplaneService.getAllAirplane(eq("Boeing"), eq(2020), eq("GA"), eq("Active")))
                .thenReturn(mockList);

        // Act
        ResponseEntity<BaseResponse<List<AirplaneResponse>>> responseEntity = 
                airplaneController.getAllAirplane("Boeing", 2020, "GA", "Active");

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals(1, responseEntity.getBody().getData().size());
        verify(airplaneService).getAllAirplane(eq("Boeing"), eq(2020), eq("GA"), eq("Active"));
    }
    
    // --- Test POST /api/airplane/create ---

    @Test
    void testCreateAirplane_Success_ReturnsCreated() {
        // Arrange
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(airplaneService.createAirplane(validRequest)).thenReturn(validResponse);

        // Act
        ResponseEntity<BaseResponse<AirplaneResponse>> responseEntity = 
                airplaneController.createAirplane(validRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.CREATED, responseEntity.getStatusCode());
        assertEquals(HttpStatus.CREATED.value(), responseEntity.getBody().getStatus());
        assertEquals(AIRPLANE_ID, responseEntity.getBody().getData().getId());
    }

    @Test
    void testCreateAirplane_Failure_BindingResultError() {
        // Arrange
        when(bindingResult.hasFieldErrors()).thenReturn(true);
        // Mock FieldError
        FieldError error = new FieldError("airplaneRequest", "model", "Model cannot be null.");
        when(bindingResult.getFieldErrors()).thenReturn(Arrays.asList(error));

        // Act
        ResponseEntity<BaseResponse<AirplaneResponse>> responseEntity = 
                airplaneController.createAirplane(validRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, responseEntity.getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST.value(), responseEntity.getBody().getStatus());
        assertTrue(responseEntity.getBody().getMessage().contains("Model cannot be null."));
        verify(airplaneService, never()).createAirplane(any());
    }

    @Test
    void testCreateAirplane_Failure_InternalServerError() {
        // Arrange
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        // Service mengembalikan null (seharusnya tidak terjadi berdasarkan service yang kita buat, tapi diuji)
        when(airplaneService.createAirplane(validRequest)).thenReturn(null); 

        // Act
        ResponseEntity<BaseResponse<AirplaneResponse>> responseEntity = 
                airplaneController.createAirplane(validRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, responseEntity.getStatusCode());
        assertEquals("Post Gagal Dibuat", responseEntity.getBody().getMessage());
    }

    // --- Test DELETE /api/airplane/delete/{id} ---

    @Test
    void testDeactivateAirplane_Success_ReturnsOk() {
        // Arrange
        AirplaneResponse cancelledResponse = validResponse.toBuilder().status("Cancelled").build();
        when(airplaneService.deactivateAirplane(AIRPLANE_ID)).thenReturn(cancelledResponse);

        // Act
        ResponseEntity<BaseResponse<AirplaneResponse>> responseEntity = 
                airplaneController.deactivateAirplane(AIRPLANE_ID);

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals("Cancelled", responseEntity.getBody().getData().getStatus());
        assertEquals("Airplane status successfully updated.", responseEntity.getBody().getMessage());
    }

    @Test
    void testDeactivateAirplane_Failure_NotFound() {
        // Arrange
        String errorMessage = "Airplane with ID GA-X not found.";
        when(airplaneService.deactivateAirplane(anyString())).thenThrow(new NoSuchElementException(errorMessage));

        // Act
        ResponseEntity<BaseResponse<AirplaneResponse>> responseEntity = 
                airplaneController.deactivateAirplane("GA-X");

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, responseEntity.getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND.value(), responseEntity.getBody().getStatus());
        assertEquals(errorMessage, responseEntity.getBody().getMessage());
    }

    @Test
    void testDeactivateAirplane_Failure_IllegalState_ActiveFlights() {
        // Arrange
        String errorMessage = "Cannot deactivate airplane. There are active flight(s).";
        when(airplaneService.deactivateAirplane(anyString())).thenThrow(new IllegalStateException(errorMessage));

        // Act
        ResponseEntity<BaseResponse<AirplaneResponse>> responseEntity = 
                airplaneController.deactivateAirplane(AIRPLANE_ID);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, responseEntity.getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST.value(), responseEntity.getBody().getStatus());
        assertEquals(errorMessage, responseEntity.getBody().getMessage());
    }
    
    @Test
    void testDeactivateAirplane_Failure_UnexpectedError() {
        // Arrange
        String errorMessage = "Database connection failed.";
        when(airplaneService.deactivateAirplane(anyString())).thenThrow(new RuntimeException(errorMessage));

        // Act
        ResponseEntity<BaseResponse<AirplaneResponse>> responseEntity = 
                airplaneController.deactivateAirplane(AIRPLANE_ID);

        // Assert
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, responseEntity.getStatusCode());
        assertTrue(responseEntity.getBody().getMessage().contains("An unexpected error occurred: Database connection failed."));
    }
}