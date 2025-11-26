package apap.ti._5.flight_2306165755_be.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import apap.ti._5.flight_2306165755_be.model.Booking;
import apap.ti._5.flight_2306165755_be.model.Flight;
import apap.ti._5.flight_2306165755_be.restdto.response.BookingResponse;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookingRepository extends JpaRepository<Booking, UUID>{

    @Query(value = "SELECT MAX(SUBSTRING(b.ticketNumber, LENGTH(:prefix) + 2, 3)) " + // +2 karena ada '-' di antara prefix dan sequence
                   "FROM bookings b " +
                   "WHERE b.ticketNumber LIKE CONCAT(:prefix, '-%')",
           nativeQuery = true)
    Optional<String> findMaxSequenceByPrefix(@Param("prefix") String prefix);

    @Query("SELECT b FROM Booking b WHERE DATE(b.createdAt) = :date")
    List<Booking> findAllByDate(@Param("date") LocalDate date);

    @Query("SELECT b FROM Booking b WHERE b.createdAt BETWEEN :startDate AND :endDate " +
           "AND b.status IN (0, 1)") 
    List<Booking> findBookingsByCreationPeriodAndValidStatus(
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate
    );
    long countByFlightAndStatus(Flight flight, int status);
    
    @Query("SELECT COUNT(b) FROM Booking b WHERE b.flight = :flight AND b.status = :status AND b.contactEmail = :customerId AND b.isDeleted = false")
    long countByFlightAndStatusAndCustomer(@Param("flight") Flight flight, @Param("status") int status, @Param("customerId") String customerId);

    List<Booking> findByUserId(UUID userId);
}
