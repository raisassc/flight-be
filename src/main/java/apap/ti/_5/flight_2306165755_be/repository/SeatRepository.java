package apap.ti._5.flight_2306165755_be.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import apap.ti._5.flight_2306165755_be.model.ClassFlight;
import apap.ti._5.flight_2306165755_be.model.Flight;
import apap.ti._5.flight_2306165755_be.model.Seat;
import apap.ti._5.flight_2306165755_be.model.Passenger;

public interface SeatRepository extends JpaRepository<Seat, Integer>{
    int countByClassFlightAndIsBookedTrue(ClassFlight classFlight);
    int countByClassFlightAndIsBookedFalse(ClassFlight classFlight);
    List<Seat> findByClassFlightAndIsBookedTrue(ClassFlight classFlight);
    Optional<Seat> findById(Integer id);
    List<Seat> findByPassengerAndClassFlight_Flight(Passenger passenger, Flight flight);
    List<Seat> findByClassFlightAndIsBookedFalseOrderBySeatCodeDesc(ClassFlight classFlight);
}

