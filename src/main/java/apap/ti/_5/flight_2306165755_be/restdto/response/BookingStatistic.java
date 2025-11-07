package apap.ti._5.flight_2306165755_be.restdto.response;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder=true)
public class BookingStatistic {
    private int totalBookings;
    private double totalRevenue;
    private String topPerformingFlight;
    private List<FlightRevenue> revenueData; // Data untuk Bar Chart
    private String periodLabel;
}
