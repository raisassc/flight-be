package apap.ti._5.flight_2306165755_be.restdto.request;

import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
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
public class FlightAddRequest {
    @NotBlank(message = "Airline wajib diisi")
    private String airlineId;

    @NotBlank(message = "Airplane ID wajib diisi")
    private String airplaneId;

    @NotBlank(message = "Terminal wajib diisi")
    private String terminal;

    @NotBlank(message = "Gate wajib diisi")
    private String gate;

    @Min(value = 0, message = "Baggage allowance tidak boleh negatif")
    private int baggageAllowance;
    private List<String> facilities;


    private String originAirport;

    @NotBlank(message = "Destination Airport wajib diisi")
    private String destinationAirport;

    @NotNull(message = "Waktu Keberangkatan (Departure Time) wajib diisi")
    private LocalDateTime departureTime;

    @NotNull(message = "Waktu Kedatangan (Arrival Time) wajib diisi")
    private LocalDateTime arrivalTime;
    private List<ClassFlightRequest> classes;

    @AssertTrue(message = "Origin dan Destination Airport tidak boleh sama")
    public boolean isAirportDifferent() {
        if (originAirport == null || destinationAirport == null) {
            return true; // Validasi @NotBlank/NotNull sudah menangani null
        }
        return !originAirport.equalsIgnoreCase(destinationAirport);
    }

    @AssertTrue(message = "Departure Time harus sebelum Arrival Time")
    public boolean isTimeValid() {
        if (departureTime == null || arrivalTime == null) {
            return true; // Validasi @NotNull sudah menangani null
        }
        return departureTime.isBefore(arrivalTime);
    }
}
