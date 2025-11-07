package apap.ti._5.flight_2306165755_be.restdto.request;

import jakarta.validation.constraints.Min;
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
    @Min(value = 1, message = "Seats capacity tidak boleh kurang dari 0")
    private int seatCapacity;
    @Min(value = 1, message = "Harga tidak boleh kurang dari 0")
    private float price;
}
