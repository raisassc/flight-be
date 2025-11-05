package apap.ti._5.flight_2306165755_be.restdto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder=true)
public class AirplaneResponse {
    private String id;
    private String airline;
    private String model;
    private int seatCapacity;
    private int manufactureYear;
    private String status;
    @DateTimeFormat(pattern = "dd-MM-yyy HH:mm")
    private LocalDateTime createdAt;

    @DateTimeFormat(pattern = "dd-MM-yyy HH:mm")
    private LocalDateTime updatedAt;
}
