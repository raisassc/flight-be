package apap.ti._5.flight_2306165755_be.restservice;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import apap.ti._5.flight_2306165755_be.model.Airline;
import apap.ti._5.flight_2306165755_be.model.Airplane;
import apap.ti._5.flight_2306165755_be.model.Flight;
import apap.ti._5.flight_2306165755_be.repository.AirlineRepository;
import apap.ti._5.flight_2306165755_be.repository.AirplaneRepository;
import apap.ti._5.flight_2306165755_be.repository.FlightRepository;
import apap.ti._5.flight_2306165755_be.restdto.request.AirplaneRequest;
import apap.ti._5.flight_2306165755_be.restdto.response.AirplaneResponse;
import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AirplaneService {
    private final AirplaneRepository airplaneRepository;
    private final AirlineRepository airlineRepository;
    private final FlightRepository flightRepository;

    public String getStatus(boolean isDeleted){
        if (isDeleted){
            return "Cancelled";
        }
        else{
            return "Active";
        }
    }

    public String generate3Letters() {
        String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
        StringBuilder sb = new StringBuilder(3);

        for (int i = 0; i < 3; i++) {
            int index = ThreadLocalRandom.current().nextInt(alphabet.length());
            sb.append(alphabet.charAt(index));
        }

        return sb.toString();
    }

    public AirplaneResponse convertToResponse(Airplane airplane){
        AirplaneResponse response = AirplaneResponse.builder()
        .id(airplane.getId())
        .airline(airplane.getAirline().getName())
        .seatCapacity(airplane.getSeatCapacity())
        .manufactureYear(airplane.getManufactureYear())
        .model(airplane.getModel())
        .status(getStatus(airplane.getIsDeleted()))
        .createdAt(airplane.getCreatedAt())
        .updatedAt(airplane.getUpdatedAt())
        .build();

        return response;
    }

    public List<AirplaneResponse> getAllAirplane(String keyword, Integer year, String airlineId, String status){
        List<Airplane> airplaneLists = airplaneRepository.findFilteredAirplanes(keyword, year, airlineId, status);
        return airplaneLists.stream().map(this::convertToResponse).collect(Collectors.toList());
    }

    public AirplaneResponse createAirplane(AirplaneRequest request){
        Airline airline = airlineRepository.findAllById(request.getAirlineId());
        Airplane airplane = new Airplane();
        airplane.setId(airline.getId() + "-" + generate3Letters());
        airplane.setAirline(airline);
        airplane.setModel(request.getModel());
        airplane.setManufactureYear(request.getManufactureYear());
        airplane.setSeatCapacity(request.getSeatCapacity());
        airplane.setIsDeleted(false);
        airplane.setCreatedAt(LocalDateTime.now());
        airplane.setUpdatedAt(LocalDateTime.now());
        airplaneRepository.save(airplane);


        airplaneRepository.save(airplane);
        return convertToResponse(airplane);
    }

    public AirplaneResponse deactivateAirplane(String id) {
    Airplane airplane = airplaneRepository.findById(id).orElse(null);
    if (airplane == null) {
        return null; // airplane tidak ditemukan di DB
    }

    if (!airplane.getIsDeleted()) {
        List<Flight> flightsByAirplane = flightRepository.findAllByAirplane(airplane);
        List<Flight> activeFlight = flightsByAirplane.stream()
                .filter(flight -> flight.getStatus() == 1 || flight.getStatus() == 2)
                .toList();

        if (!activeFlight.isEmpty()) {
            return null; // masih ada flight aktif
        }

        airplane.setIsDeleted(true);
    } else {
        airplane.setIsDeleted(false);
    }
    airplane.setUpdatedAt(LocalDateTime.now());
    airplaneRepository.save(airplane);
    return convertToResponse(airplane);
}


}
