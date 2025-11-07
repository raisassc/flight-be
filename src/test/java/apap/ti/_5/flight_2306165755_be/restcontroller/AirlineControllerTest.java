package apap.ti._5.flight_2306165755_be.restcontroller;

import apap.ti._5.flight_2306165755_be.restdto.response.AirlineResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.BaseResponse;
import apap.ti._5.flight_2306165755_be.restservice.AirlineService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AirlineControllerTest {

    @Mock
    private AirlineService airlineService;

    @InjectMocks
    private AirlineController airlineController;

    private AirlineResponse airlineResponse1;
    private AirlineResponse airlineResponse2;
    private List<AirlineResponse> mockList;

    @BeforeEach
    void setUp() {
        airlineResponse1 = AirlineResponse.builder().id("GA").name("Garuda").build();
        airlineResponse2 = AirlineResponse.builder().id("SQ").name("Singapore").build();
        mockList = Arrays.asList(airlineResponse1, airlineResponse2);
    }

    @Test
    void testGetAllAirline_Success() {
        // Arrange
        when(airlineService.getAllAirline()).thenReturn(mockList);

        // Act
        ResponseEntity<BaseResponse<List<AirlineResponse>>> responseEntity = 
                airlineController.getAllAirline();

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        BaseResponse<List<AirlineResponse>> body = responseEntity.getBody();
        assertNotNull(body);
        assertEquals(HttpStatus.OK.value(), body.getStatus());
        assertEquals(2, body.getData().size());
        assertEquals("Garuda", body.getData().get(0).getName());
    }
}