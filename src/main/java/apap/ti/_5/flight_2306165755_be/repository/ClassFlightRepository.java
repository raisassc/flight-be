package apap.ti._5.flight_2306165755_be.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import apap.ti._5.flight_2306165755_be.model.ClassFlight;

public interface ClassFlightRepository extends JpaRepository<ClassFlight, Integer>{
    Optional<ClassFlight> findById(int id);
    List<ClassFlight> findByFlightId(String flightId);
}
    

