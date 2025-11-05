package apap.ti._5.flight_2306165755_be.restdto.response;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder=true)
public class FlightResponse {
    private String id;
    private String airline; 
    private String airplane;
    private String originAirportCode; // Maps to originalAirport in Vue
    private String destinationAirportCode; // Maps to destinationAirport in Vue
    private LocalDateTime departureTime;
    private LocalDateTime arrivalTime;
    private String terminal;
    private String gate;
    private int baggageAllowance;
    private String facilities; // Changed from Text to String for JSON serialization
    private String status;
    private List<ClassFlightResponse> classes;
    private String duration;
}


