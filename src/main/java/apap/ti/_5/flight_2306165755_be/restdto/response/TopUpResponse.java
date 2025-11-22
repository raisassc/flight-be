package apap.ti._5.flight_2306165755_be.restdto.response;

import java.time.LocalDateTime;
import java.util.UUID;

import apap.ti._5.flight_2306165755_be.model.TopUpTransaction.TransactionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class TopUpResponse {
    private UUID transactionId;
    private UUID endUserId;
    private Long amount;
    private UUID paymentMethodId; 
    private String paymentMethodDisplayName; 
    private TransactionStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
