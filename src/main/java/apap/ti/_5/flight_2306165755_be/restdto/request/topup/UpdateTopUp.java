package apap.ti._5.flight_2306165755_be.restdto.request.topup;

import apap.ti._5.flight_2306165755_be.model.TopUpTransaction.TransactionStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class UpdateTopUp {
    @NotNull(message = "Status baru tidak boleh kosong")
    private TransactionStatus newStatus;
}
