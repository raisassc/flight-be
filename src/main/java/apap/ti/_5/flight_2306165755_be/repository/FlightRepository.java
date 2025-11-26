package apap.ti._5.flight_2306165755_be.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import apap.ti._5.flight_2306165755_be.model.Airplane;
import apap.ti._5.flight_2306165755_be.model.Flight;

public interface FlightRepository extends JpaRepository<Flight, String>{
    List<Flight> findAllByIsDeletedIsFalse();

    @Query("SELECT f FROM Flight f WHERE f.status=1 OR f.status=2")
    List<Flight> findActiveFlights();

    List<Flight> findAllByAirplane(Airplane airplane);

    @Query(value = "SELECT MAX(SUBSTRING(f.id, LENGTH(:airplaneId) + 2, 3)) " +
                   // GANTI DARI 'flight' KE 'flights'
                   "FROM flights f " + 
                   "WHERE f.id LIKE CONCAT(:airplaneId, '-%')", 
           nativeQuery = true)
    Optional<String> findMaxSequenceByAirplaneId(@Param("airplaneId") String airplaneId);
    List<Flight> findAllByIsDeletedFalse();
}
