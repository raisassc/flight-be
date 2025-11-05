package apap.ti._5.flight_2306165755_be.restservice;

import java.util.List;

import org.springframework.stereotype.Service;

import apap.ti._5.flight_2306165755_be.model.Airline;
import apap.ti._5.flight_2306165755_be.model.Airplane;
import apap.ti._5.flight_2306165755_be.repository.AirlineRepository;
import apap.ti._5.flight_2306165755_be.restdto.response.AirlineResponse;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AirlineService {

    private final AirlineRepository airlineRepository;

    public AirlineResponse convertToDto(Airline airline){
        AirlineResponse response = AirlineResponse.builder()
        .id(airline.getId())
        .name(airline.getName())
        .build();
        return response;
    }
    public int numberOfAirlines(){
        return airlineRepository.findAll().size();
    }

    public List<AirlineResponse> getAllAirline(){
        List<Airline> airlines = airlineRepository.findAll();
        return airlines.stream().map((Airline airline) -> convertToDto(airline)).toList();
    }
}
