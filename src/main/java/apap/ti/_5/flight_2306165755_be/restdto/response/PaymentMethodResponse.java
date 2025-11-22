package apap.ti._5.flight_2306165755_be.restdto.response;

import java.time.LocalDateTime;
import java.util.UUID;

import apap.ti._5.flight_2306165755_be.model.PaymentMethod.Status;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class PaymentMethodResponse {
    private UUID paymentMethodId;
    private String methodName; 
    private String provider;
    private Status status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String displayName; 
    public String getDisplayName() {
        if (methodName != null && provider != null) {
            return methodName + " - " + provider;
        }
        return methodName; 
    }
}
