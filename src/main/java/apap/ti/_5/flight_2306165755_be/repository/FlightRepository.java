package apap.ti._5.flight_2306165755_be.repository;

import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

import apap.ti._5.flight_2306165755_be.model.Flight;

public interface FlightRepository extends JpaRepository<Flight, String>{
    List<Flight> findAllByIsDeletedIsFalse();

    @Query("SELECT f FROM Flight f WHERE f.status=1 OR f.status=2")
    List<Flight> findActiveFlights();
}
