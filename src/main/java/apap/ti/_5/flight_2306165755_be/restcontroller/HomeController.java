package apap.ti._5.flight_2306165755_be.restcontroller;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import apap.ti._5.flight_2306165755_be.restdto.response.BaseResponse;
import apap.ti._5.flight_2306165755_be.restservice.AirlineService;
import apap.ti._5.flight_2306165755_be.restservice.BookingService;
import apap.ti._5.flight_2306165755_be.restservice.FlightService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class HomeController {
    private final FlightService flightService;
    private final AirlineService airlineService;
    private final BookingService bookingService;

    @PreAuthorize("hasAnyAuthority('SUPERADMIN', 'FLIGHT_AIRLINE')")
    @GetMapping("/home")
    public ResponseEntity<BaseResponse<Map<String, Integer>>> getHome(){
        Map<String, Integer> data = new HashMap<>();
        data.put("Active Flights", flightService.activeFlightsToday());
        data.put("today's booking", bookingService.todaysBooking());
        data.put("Active Airlines", airlineService.numberOfAirlines());

        var baseResponse = new BaseResponse<Map<String, Integer>>();

        baseResponse.setStatus(HttpStatus.OK.value());
        baseResponse.setData(data);
        baseResponse.setMessage("Get all data successfully");
        baseResponse.setTimestamp(new Date());
        return new ResponseEntity<>(baseResponse, HttpStatus.OK);

    }
}
