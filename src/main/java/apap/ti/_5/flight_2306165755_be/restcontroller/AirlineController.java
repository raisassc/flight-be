package apap.ti._5.flight_2306165755_be.restcontroller;

import java.util.Date;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import apap.ti._5.flight_2306165755_be.model.Airline;
import apap.ti._5.flight_2306165755_be.repository.AirlineRepository;
import apap.ti._5.flight_2306165755_be.restdto.response.AirlineResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.AirplaneResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.BaseResponse;
import apap.ti._5.flight_2306165755_be.restservice.AirlineService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AirlineController {
    private final AirlineService airlineService;

    @GetMapping("/airline")
    public ResponseEntity<BaseResponse<List<AirlineResponse>>> getAllAirline(){

        var baseResponse = new BaseResponse<List<AirlineResponse>>();
        baseResponse.setStatus(HttpStatus.OK.value());
        baseResponse.setMessage("Get All Airpline Successfully");
        baseResponse.setData(airlineService.getAllAirline());
        baseResponse.setTimestamp(new Date());
        return new ResponseEntity<>(baseResponse, HttpStatus.OK);
    }
    
}


