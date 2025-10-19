package apap.ti._5.flight_2306165755_be.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import apap.ti._5.flight_2306165755_be.model.Booking;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, String>{
    
    @Query("SELECT b FROM Booking b WHERE DATE(b.createdAt) = :date")
    List<Booking> findAllByDate(@Param("date") LocalDate date);
}
