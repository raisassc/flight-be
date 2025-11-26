package apap.ti._5.flight_2306165755_be.restdto.response;

import apap.ti._5.flight_2306165755_be.restdto.response.PassengerResponse;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder=true)
public class BookingResponse {
    private UUID bookingCode;
    private String flightNumber;
    private String originAirport;
    private String destinationAirport;
    private String ticketNumber;
    private LocalDateTime departureTime;
    private LocalDateTime arrivalTime;
    private String terminal;
    private String gate;
    private int baggageAllowance; 
    private String contactEmail;
    private String contactPhone;

    private String classType;
    private Integer classFlightId;
    private int passengerCount;

    private float totalPrice;
    private String statusBooking;
    private List<PassengerResponse> passengers;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}