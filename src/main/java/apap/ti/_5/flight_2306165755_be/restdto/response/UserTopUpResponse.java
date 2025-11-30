package apap.ti._5.flight_2306165755_be.restdto.response;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class UserTopUpResponse {
    private UUID id;
    private String username;
    private Long saldo; 
    private String transactionTime; 
    private String status = "SUCCESS"; 
}
