package apap.ti._5.flight_2306165755_be.restdto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class ClassFlightRequest {
    private Integer id;
    private String classType;
    private int seatCapacity;
    private float price;
}
