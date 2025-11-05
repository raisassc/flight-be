package apap.ti._5.flight_2306165755_be.restdto.request;

import java.util.List;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class BookingRequest {
    private String id;
    private String flightId;
    private Integer classFlight;
    private String contactEmail; 
    private String contactPhone; 
    private int passengerCount;
    private List<UUID> passengerId; 
    private List<PassengerRequest> seatPassanger;
}
