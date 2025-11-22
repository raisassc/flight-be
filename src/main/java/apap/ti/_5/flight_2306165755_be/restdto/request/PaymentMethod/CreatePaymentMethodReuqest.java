package apap.ti._5.flight_2306165755_be.restdto.request.PaymentMethod;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class CreatePaymentMethodReuqest {
    @NotBlank(message = "Method Name tidak boleh kosong")
    private String methodName; 

    @NotBlank(message = "Provider tidak boleh kosong")
    private String provider;
}
