package apap.ti._5.flight_2306165755_be.restdto.response;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder=true)
public class ClassFlightResponse {
    private int id;
    private String airplaneId;
    private String flightId;
    private String classType; 
    private int seatCapacity;
    private int availableSeats;
    private List<SeatResponse> seats;
    private Float price;
}
