package apap.ti._5.flight_2306165755_be.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import apap.ti._5.flight_2306165755_be.model.Airplane;
import apap.ti._5.flight_2306165755_be.model.Flight;

public interface FlightRepository extends JpaRepository<Flight, String>{
    List<Flight> findAllByIsDeletedIsFalse();

    @Query("SELECT f FROM Flight f " +
           "WHERE (f.status = 1 OR f.status = 2) " +
           "AND (f.isDeleted IS NULL OR f.isDeleted = FALSE) " +
           "AND f.departureTime >= :startOfDay AND f.departureTime < :endOfNextDay")
    List<Flight> findActiveFlightsToday(
        @Param("startOfDay") LocalDateTime startOfDay,
        @Param("endOfNextDay") LocalDateTime endOfNextDay
    );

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
    @Query("SELECT DISTINCT f FROM Flight f JOIN Booking b ON f.id = b.flight.id " +
           "WHERE b.userId = :customerId " + 
           "AND b.status = 1 " + 
           "AND (f.status = 1 OR f.status = 4) " +
           "AND (f.isDeleted IS NULL OR f.isDeleted = FALSE) " +
           "AND f.departureTime BETWEEN :now AND :upperBound")
    List<Flight> findCustomerFlightsByTimeAndStatus(
        @Param("customerId") UUID customerId,
        @Param("now") LocalDateTime now,
        @Param("upperBound") LocalDateTime upperBound
    );
}
