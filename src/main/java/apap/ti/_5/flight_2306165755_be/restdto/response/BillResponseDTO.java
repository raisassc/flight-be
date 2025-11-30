package apap.ti._5.flight_2306165755_be.restdto.response;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BillResponseDTO {
    private UUID id;
    private String customerId;
    private String serviceName;
    private String serviceReferenceId;
    private String description;
    private Long amount;
    private Integer status; 
    private LocalDateTime createdDate;
    private LocalDateTime updatedDate;
}