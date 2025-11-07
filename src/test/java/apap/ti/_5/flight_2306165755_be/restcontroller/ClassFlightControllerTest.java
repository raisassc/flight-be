package apap.ti._5.flight_2306165755_be.restcontroller;

import apap.ti._5.flight_2306165755_be.restdto.response.BaseResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.ClassFlightResponse;
import apap.ti._5.flight_2306165755_be.restservice.ClassFlightService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ClassFlightControllerTest {

    @Mock
    private ClassFlightService classFlightService;

    @InjectMocks
    private ClassFlightController classFlightController;

    private ClassFlightResponse validResponse;
    private final Integer CLASS_ID = 10;

    @BeforeEach
    void setUp() {
        validResponse = ClassFlightResponse.builder()
                .id(CLASS_ID)
                .classType("Economy")
                .flightId("FL-001")
                .build();
    }

    // --- Test DELETE /api/class-flight/{classFlightId} ---

    @Test
    void testDeleteClassFlight_Success_ReturnsOk() {
        // Arrange
        when(classFlightService.deleteClassFlight(CLASS_ID)).thenReturn(validResponse);

        // Act
        ResponseEntity<BaseResponse<ClassFlightResponse>> responseEntity =
                classFlightController.deleteClassFlight(CLASS_ID);

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals(CLASS_ID, responseEntity.getBody().getData().getId());
        assertEquals("ClassFlight deleted successfully.", responseEntity.getBody().getMessage());
        verify(classFlightService).deleteClassFlight(CLASS_ID);
    }

    @Test
    void testDeleteClassFlight_Failure_EntityNotFound() {
        // Arrange
        String errorMessage = "ClassFlight not found with ID: 99";
        when(classFlightService.deleteClassFlight(anyInt())).thenThrow(new EntityNotFoundException(errorMessage));

        // Act
        ResponseEntity<BaseResponse<ClassFlightResponse>> responseEntity =
                classFlightController.deleteClassFlight(99);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, responseEntity.getStatusCode());
        assertEquals("Failed to delete ClassFlight: " + errorMessage, responseEntity.getBody().getMessage());
    }

    @Test
    void testDeleteClassFlight_Failure_IllegalState_BookedSeats() {
        // Arrange
        String errorMessage = "Cannot delete class 'Economy' because it has 5 booked seats.";
        when(classFlightService.deleteClassFlight(anyInt())).thenThrow(new IllegalStateException(errorMessage));

        // Act
        ResponseEntity<BaseResponse<ClassFlightResponse>> responseEntity =
                classFlightController.deleteClassFlight(CLASS_ID);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, responseEntity.getStatusCode());
        assertEquals("Failed to delete ClassFlight: " + errorMessage, responseEntity.getBody().getMessage());
    }

    @Test
    void testDeleteClassFlight_Failure_UnexpectedError() {
        // Arrange
        String errorMessage = "Database is down.";
        when(classFlightService.deleteClassFlight(anyInt())).thenThrow(new RuntimeException(errorMessage));

        // Act
        ResponseEntity<BaseResponse<ClassFlightResponse>> responseEntity =
                classFlightController.deleteClassFlight(CLASS_ID);

        // Assert
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, responseEntity.getStatusCode());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR.value(), responseEntity.getBody().getStatus());
        verify(classFlightService).deleteClassFlight(CLASS_ID);
    }
}