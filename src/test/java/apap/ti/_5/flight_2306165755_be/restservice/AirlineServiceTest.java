package apap.ti._5.flight_2306165755_be.restservice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;

import apap.ti._5.flight_2306165755_be.model.Airline;
import apap.ti._5.flight_2306165755_be.repository.AirlineRepository;
import apap.ti._5.flight_2306165755_be.restdto.response.AirlineResponse;

@ExtendWith(MockitoExtension.class)
public class AirlineServiceTest {
    @Mock
    private AirlineRepository airlineRepository;

    @InjectMocks
    private AirlineService airlineService;

    private Airline airline1;
    private Airline airline2;
    private AirlineResponse airlineResponse1;
    private AirlineResponse airlineResponse2;

    @BeforeEach
    void setUp() {
        // Setup mock data
        airline1 = Airline.builder()
                .id("AL-001")
                .name("Garuda Indonesia")
                .country("Indonesia")
                .build();

        airline2 = Airline.builder()
                .id("AL-002")
                .name("Singapore Airlines")
                .country("Singapore")
                .build();

        airlineResponse1 = AirlineResponse.builder()
                .id("AL-001")
                .name("Garuda Indonesia")
                .build();

        airlineResponse2 = AirlineResponse.builder()
                .id("AL-002")
                .name("Singapore Airlines")
                .build();
    }

    /**
     * Test case untuk convertToDto.
     * Memastikan konversi dari model Airline ke AirlineResponse berhasil.
     */
    @Test
    void testConvertToDto_Success() {
        // Act
        AirlineResponse result = airlineService.convertToDto(airline1);

        // Assert
        assertEquals(airlineResponse1.getId(), result.getId());
        assertEquals(airlineResponse1.getName(), result.getName());
    }

    /**
     * Test case untuk numberOfAirlines.
     * Skenario: Repository mengembalikan daftar dengan 2 maskapai.
     */
    @Test
    void testNumberOfAirlines_TwoAirlines() {
        // Arrange
        List<Airline> mockAirlines = Arrays.asList(airline1, airline2);
        when(airlineRepository.findAll()).thenReturn(mockAirlines);

        // Act
        int result = airlineService.numberOfAirlines();

        // Assert
        assertEquals(2, result);
    }

    /**
     * Test case untuk numberOfAirlines.
     * Skenario: Repository mengembalikan daftar kosong (tidak ada maskapai).
     */
    @Test
    void testNumberOfAirlines_NoAirlines() {
        // Arrange
        when(airlineRepository.findAll()).thenReturn(Collections.emptyList());

        // Act
        int result = airlineService.numberOfAirlines();

        // Assert
        assertEquals(0, result);
    }

    /**
     * Test case untuk getAllAirline.
     * Skenario: Repository mengembalikan daftar 2 maskapai.
     * Memastikan hasil konversi ke DTO benar.
     */
    @Test
    void testGetAllAirline_TwoAirlines() {
        // Arrange
        List<Airline> mockAirlines = Arrays.asList(airline1, airline2);
        List<AirlineResponse> expectedResponses = Arrays.asList(airlineResponse1, airlineResponse2);
        when(airlineRepository.findAll()).thenReturn(mockAirlines);

        // Act
        List<AirlineResponse> result = airlineService.getAllAirline();

        // Assert
        assertEquals(expectedResponses.size(), result.size());
        assertEquals(expectedResponses.get(0).getId(), result.get(0).getId());
        assertEquals(expectedResponses.get(0).getName(), result.get(0).getName());
        assertEquals(expectedResponses.get(1).getId(), result.get(1).getId());
        assertEquals(expectedResponses.get(1).getName(), result.get(1).getName());
    }

    /**
     * Test case untuk getAllAirline.
     * Skenario: Repository mengembalikan daftar kosong.
     * Memastikan hasil yang dikembalikan juga kosong.
     */
    @Test
    void testGetAllAirline_NoAirlines() {
        // Arrange
        when(airlineRepository.findAll()).thenReturn(Collections.emptyList());

        // Act
        List<AirlineResponse> result = airlineService.getAllAirline();

        // Assert
        assertEquals(0, result.size());
    }
}
