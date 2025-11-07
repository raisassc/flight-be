package apap.ti._5.flight_2306165755_be.restcontroller;

import apap.ti._5.flight_2306165755_be.restdto.response.BaseResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.PassengerResponse;
import apap.ti._5.flight_2306165755_be.restservice.PassengerService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class PassangerControllerTest {

    @Mock
    private PassengerService passengerService;

    @InjectMocks
    private PassangerController passangerController;

    // --- Test GET /api/passengers ---

    @Test
    void testGetAllPassengers_Success_ReturnsData() {
        // Arrange
        PassengerResponse p1 = PassengerResponse.builder().id(UUID.randomUUID()).fullname("Risa").build();
        List<PassengerResponse> mockList = Arrays.asList(p1);
        when(passengerService.getAllPassangers()).thenReturn(mockList);

        // Act
        ResponseEntity<BaseResponse<List<PassengerResponse>>> responseEntity =
                passangerController.getAllPassengers();

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals(1, responseEntity.getBody().getData().size());
        assertEquals("passengers retrieved successfully", responseEntity.getBody().getMessage());
    }

    @Test
    void testGetAllPassengers_Success_ReturnsEmptyList() {
        // Arrange
        when(passengerService.getAllPassangers()).thenReturn(Collections.emptyList());

        // Act
        ResponseEntity<BaseResponse<List<PassengerResponse>>> responseEntity =
                passangerController.getAllPassengers();

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertTrue(responseEntity.getBody().getData().isEmpty());
    }
}