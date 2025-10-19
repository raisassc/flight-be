package apap.ti._5.flight_2306165755_be.restservice;

import java.util.List;

import org.springframework.stereotype.Service;

import apap.ti._5.flight_2306165755_be.model.Airline;
import apap.ti._5.flight_2306165755_be.repository.AirlineRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AirlineService {

    private final AirlineRepository airlineRepository;

    public int numberOfAirlines(){
        return airlineRepository.findAll().size();
    }
}
