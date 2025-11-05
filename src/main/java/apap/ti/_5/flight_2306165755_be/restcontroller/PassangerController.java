package apap.ti._5.flight_2306165755_be.restcontroller;

import java.util.Date;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import apap.ti._5.flight_2306165755_be.restdto.response.BaseResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.FlightResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.PassengerResponse;
import apap.ti._5.flight_2306165755_be.restservice.FlightService;
import apap.ti._5.flight_2306165755_be.restservice.PassengerService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PassangerController {
    private final PassengerService passengerService;

    @GetMapping("/passengers")
    public ResponseEntity<BaseResponse<List<PassengerResponse>>> getAllPassengers(){
        var baseResponse = new BaseResponse<List<PassengerResponse>>();
        List<PassengerResponse> flights = passengerService.getAllPassangers();
        baseResponse.setStatus(HttpStatus.OK.value());
        baseResponse.setData(flights);
        baseResponse.setMessage("passengers retrieved successfully");
        baseResponse.setTimestamp(new Date());
        return new ResponseEntity<>(baseResponse, HttpStatus.OK);

    }
}
