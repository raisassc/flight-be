package apap.ti._5.flight_2306165755_be.restdto.response;

import java.time.LocalDate;
import java.util.UUID;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder=true)
public class PassengerResponse {
    private UUID id;
    private String fullname;
    private LocalDate birthDate;
    private int gender; 
    private String idPassport;
    private List<SeatResponse> seatList; 
}
