package apap.ti._5.flight_2306165755_be.restdto.response;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SeatResponse {
    
    private Integer id;
    private Integer classFlightId; 
    private UUID passengerId; 
    private String seatCode;
    private Boolean isBooked;
    private String bookingStatus; 
}
