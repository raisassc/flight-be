package apap.ti._5.flight_2306165755_be.restdto.request.PaymentMethod;

import apap.ti._5.flight_2306165755_be.model.PaymentMethod.Status;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class UpdatePaymentMethodRequest {
    @NotNull(message = "Status baru tidak boleh kosong")
    private Status newStatus;
}
