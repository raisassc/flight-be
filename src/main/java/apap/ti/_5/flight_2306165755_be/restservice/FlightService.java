package apap.ti._5.flight_2306165755_be.restservice;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import apap.ti._5.flight_2306165755_be.model.Flight;
import apap.ti._5.flight_2306165755_be.repository.FlightRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FlightService {
    private final FlightRepository flightRepository;
    public int activeFlights(){
        List<Flight> activeFlight = flightRepository.findActiveFlights();
        return activeFlight.size();
    }
}
