package apap.ti._5.flight_2306165755_be.restdto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder=true)
public class FlightRevenue {
    private String flightId;
    private double revenue; 
}
