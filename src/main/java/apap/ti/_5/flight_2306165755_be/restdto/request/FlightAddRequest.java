package apap.ti._5.flight_2306165755_be.restdto.request;

import java.time.LocalDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class FlightAddRequest {
    private String airlineId;
    private String airplaneId;
    private String terminal;
    private String gate;
    private int baggageAllowance;
    private List<String> facilities;
    private String originAirport;
    private String destinationAirport;
    private LocalDateTime departureTime;
    private LocalDateTime arrivalTime;
    private List<ClassFlightRequest> classes;
}
