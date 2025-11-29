package apap.ti._5.flight_2306165755_be.restservice;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import apap.ti._5.flight_2306165755_be.model.Flight;
import apap.ti._5.flight_2306165755_be.repository.BookingRepository;
import apap.ti._5.flight_2306165755_be.repository.FlightRepository;
import apap.ti._5.flight_2306165755_be.restdto.response.FlightReminderResponse;
import apap.ti._5.flight_2306165755_be.security.jwt.JwtUtils;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FlightReminderService {

    private final FlightRepository flightRepository;
    private final BookingRepository bookingRepository;
    private final JwtUtils jwtUtils;
    private final RoleService roleService;

    public List<FlightReminderResponse> getFlightReminders(Integer intervalHours, UUID customerId) {
        String token = jwtUtils.getTokenFromContext();
        if (token == null) {
            throw new RuntimeException("Authorization token not found. User not authenticated.");
        }

        boolean isCustomer = roleService.isCustomer(token);
        boolean isSuperAdmin = roleService.isSuperAdmin(token);
        boolean isFlightAirline = roleService.isFlightAirline(token);

        if (!isCustomer && !isSuperAdmin && !isFlightAirline) {
            throw new RuntimeException("User not authorized to access flight reminders.");
        }

        if (intervalHours == null || intervalHours <= 0) intervalHours = 3;

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime upperBound = now.plusHours(intervalHours);
        
        UUID targetCustomerId = null; 
        
        if (isCustomer) {
            targetCustomerId = jwtUtils.getIdFromJwtToken(token);
            if (customerId != null && !customerId.equals(targetCustomerId)) {
                throw new RuntimeException("Customer not authorized to access other customer's flight reminders.");
            }
        } else if (customerId != null) {
            targetCustomerId = customerId;
        }
        
        List<Flight> flights;

        if (isCustomer || targetCustomerId != null) {
            flights = flightRepository.findCustomerFlightsByTimeAndStatus(
                targetCustomerId, 
                now, 
                upperBound
            );
            
        } else {
            flights = flightRepository.findAll().stream()
                    .filter(f -> f.getIsDeleted()==null || f.getIsDeleted()==false)
                    .filter(f -> f.getStatus() == 1 || f.getStatus() == 4)
                    .filter(f -> f.getDepartureTime().isAfter(now) && f.getDepartureTime().isBefore(upperBound))
                    .collect(Collectors.toList());
        }

        if (flights.isEmpty()) { 
            return Collections.emptyList();
        }
        
        final UUID finalTargetCustomerId = targetCustomerId;
        final boolean finalIsCustomer = isCustomer;

        return flights.stream().map(flight -> {
            long totalPaid;
            long totalUnpaid;
            
            if (finalIsCustomer || finalTargetCustomerId != null) {
                UUID currentFilterId = finalIsCustomer ? jwtUtils.getIdFromJwtToken(token) : finalTargetCustomerId;
                
                totalPaid = bookingRepository.countByFlightAndStatusAndCustomer(flight, 1, currentFilterId);
                totalUnpaid = bookingRepository.countByFlightAndStatusAndCustomer(flight, 0, currentFilterId); 
                
            } else {
                totalPaid = bookingRepository.countByFlightAndStatus(flight, 1);
                totalUnpaid = bookingRepository.countByFlightAndStatus(flight, 0);
            }

            long remainingTimeMinutes = Duration.between(now, flight.getDepartureTime()).toMinutes();

            return FlightReminderResponse.builder()
                        .flightNumber(flight.getId())
                        .airline(flight.getAirline().getName())
                        .origin(flight.getOriginAirportCode())
                        .destination(flight.getDestinationAirportCode())
                        .departureTime(flight.getDepartureTime())
                        .remainingTime(remainingTimeMinutes)
                        .status(flight.getStatus() == 1 ? "Delayed" : (flight.getStatus() == 4 ? "Alert" : "Unknown")) 
                        .totalPaidBookings(totalPaid)
                        .totalUnpaidBookings(totalUnpaid)
                        .build();
        }).collect(Collectors.toList());
    }
}
