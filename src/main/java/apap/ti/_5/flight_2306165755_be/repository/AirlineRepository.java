package apap.ti._5.flight_2306165755_be.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import apap.ti._5.flight_2306165755_be.model.Airline;
import java.util.List;

public interface AirlineRepository extends JpaRepository<Airline, String>{
    List<Airline> findAll();
    Airline findAllById(String id);
}
