package apap.ti._5.flight_2306165755_be.restdto.response;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FlightReminderResponse {
    private String flightNumber;
    private String airline;
    private String origin;
    private String destination;
    private LocalDateTime departureTime;
    private long remainingTime; 
    private String status;
    private long totalPaidBookings;
    private long totalUnpaidBookings;
}
