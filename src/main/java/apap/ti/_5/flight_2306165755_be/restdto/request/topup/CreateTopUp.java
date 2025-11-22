package apap.ti._5.flight_2306165755_be.restdto.request.topup;


import java.util.UUID;

import apap.ti._5.flight_2306165755_be.model.PaymentMethod;
import jakarta.persistence.Column;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class CreateTopUp {
    private UUID endUserId;

    @NotNull(message = "Amount tidak boleh kosong")
    @DecimalMin(value = "0.01", inclusive = true, message = "Amount harus positif")
    private Long amount;

    @NotNull(message = "Payment Method ID tidak boleh kosong")
    private UUID paymentMethodId;
}
