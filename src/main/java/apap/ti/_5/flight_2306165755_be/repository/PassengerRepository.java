package apap.ti._5.flight_2306165755_be.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import apap.ti._5.flight_2306165755_be.model.Passenger;

public interface PassengerRepository extends JpaRepository<Passenger, UUID>{
    Optional<Passenger> findById(UUID id);
    
}
