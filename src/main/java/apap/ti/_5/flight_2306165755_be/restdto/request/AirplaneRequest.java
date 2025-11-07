package apap.ti._5.flight_2306165755_be.restdto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.AssertTrue;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Year;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class AirplaneRequest {

    @NotBlank(message = "Airline ID tidak boleh kosong")
    private String airlineId;

    @NotBlank(message = "Model tidak boleh kosong")
    private String model;

    @Min(value = 1, message = "Seat capacity harus lebih dari 0")
    private int seatCapacity;

    @NotNull(message = "Tahun pembuatan tidak boleh kosong")
    private Integer manufactureYear;


    @AssertTrue(message = "Tahun pembuatan harus kurang dari atau sama dengan tahun sekarang")
    public boolean isManufactureYearValid() {
    final int EARLIEST_YEAR = 1990; 
    
    // 1. Cek null
    if (manufactureYear == null) {
        return true; 
    }

    boolean isNotFuture = manufactureYear <= Year.now().getValue();

    boolean isNotTooOld = manufactureYear > EARLIEST_YEAR;

    return isNotFuture && isNotTooOld;
    }
}
