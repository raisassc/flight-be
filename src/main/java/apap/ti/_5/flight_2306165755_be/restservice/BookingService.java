package apap.ti._5.flight_2306165755_be.restservice;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import apap.ti._5.flight_2306165755_be.model.Booking;
import apap.ti._5.flight_2306165755_be.model.ClassFlight;
import apap.ti._5.flight_2306165755_be.model.Flight;
import apap.ti._5.flight_2306165755_be.model.Passenger;
import apap.ti._5.flight_2306165755_be.model.Seat;
import apap.ti._5.flight_2306165755_be.repository.BookingRepository;
import apap.ti._5.flight_2306165755_be.repository.ClassFlightRepository;
import apap.ti._5.flight_2306165755_be.repository.FlightRepository;
import apap.ti._5.flight_2306165755_be.repository.PassengerRepository;
import apap.ti._5.flight_2306165755_be.repository.SeatRepository;
import apap.ti._5.flight_2306165755_be.restdto.request.BookingRequest;
import apap.ti._5.flight_2306165755_be.restdto.request.PassengerRequest;
import apap.ti._5.flight_2306165755_be.restdto.response.BillResponseDTO;
import apap.ti._5.flight_2306165755_be.restdto.response.BookingResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.PassengerResponse;
import apap.ti._5.flight_2306165755_be.security.jwt.JwtUtils;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import apap.ti._5.flight_2306165755_be.restdto.response.BookingStatistic;
import apap.ti._5.flight_2306165755_be.restdto.response.FlightRevenue;

@Service
@RequiredArgsConstructor
public class BookingService {
    private final BookingRepository bookingRepository;
    private final FlightRepository flightRepository;
    private final ClassFlightRepository classFlightRepository;
    private final PassengerRepository passengerRepository;
    private final PassengerService passengerService;
    private final SeatRepository seatRepository;
    private final JwtUtils jwtUtils;
    private final RoleService roleService;
    private final ExternalApiService externalApiService;
    public int todaysBooking(){
        List<Booking> todaysBooking = bookingRepository.findAllByDate(LocalDate.now());
        return todaysBooking.size();
    }

    public String mapStatusToString(int status) {
        switch (status) {
            case 0: return "Unpaid";
            case 1: return "Paid";
            case 2: return "Cancelled";
            case 3: return "Rescheduled";
            default: return "Unknown";
        }
    }

    public Integer mapStringToStatus(String status) {
        if (status == null) return null;

        switch (status.toLowerCase()) {
            case "unpaid": return 0;
            case "paid": return 1;
            case "cancelled": return 2;
            case "rescheduled": return 3;
            default: return null;
        }
    }


    public synchronized String generateBookingCode(Flight flight) {
        String flightId = flight.getId();
        String originCode = flight.getOriginAirportCode();
        String destinationCode = flight.getDestinationAirportCode();
        String prefix = String.format("%s-%s-%s", flightId, originCode, destinationCode);
        Optional<String> lastSequenceOpt = bookingRepository.findMaxSequenceByPrefix(prefix);
        
        int lastSequenceNumber = 0;
        if (lastSequenceOpt.isPresent()) {
            try {
                String sequenceStr = lastSequenceOpt.get();
                if (sequenceStr != null && !sequenceStr.trim().isEmpty()) {
                    lastSequenceNumber = Integer.parseInt(sequenceStr.trim());
                }
            } catch (NumberFormatException e) {
                 System.err.println("Error parsing sequence number: " + e.getMessage());
            }
        }

        int newSequence = lastSequenceNumber + 1;
        String newSequenceStr = String.format("%03d", newSequence); 
        
        return prefix + "-" + newSequenceStr;
    }


    public BookingResponse convertToResponse(Booking booking) {
        Flight flight = booking.getFlight();
        ClassFlight classFlight = booking.getClassFlight();
        List<PassengerResponse> passengers = booking.getPassengers().stream()
            .map(passengerService::convertToResponse) 
            .collect(Collectors.toList());
        float calculatedTotalPrice = classFlight.getPrice() * booking.getPassengerCount();
        if(booking.getIsDeleted()==true){
            booking.setStatus(2);
        }

        BookingResponse response = BookingResponse.builder()
            .bookingCode(booking.getId()) 
            .flightNumber(flight.getId())
            .originAirport(flight.getOriginAirportCode())
            .destinationAirport(flight.getDestinationAirportCode())
            .departureTime(flight.getDepartureTime())
            .arrivalTime(flight.getArrivalTime())
            .terminal(flight.getTerminal())
            .gate(flight.getGate())
            .baggageAllowance(flight.getBaggageAllowance())
            .classType(classFlight.getClassType())
            .classFlightId(classFlight.getId())
            .ticketNumber(booking.getTicketNumber())
            .passengerCount(booking.getPassengerCount()) 
            .contactEmail(booking.getContactEmail())
            .contactPhone(booking.getContactPhone())
            .totalPrice(calculatedTotalPrice)
            .passengers(passengers)
            .statusBooking(mapStatusToString(booking.getStatus()))
            .createdAt(booking.getCreatedAt())
            .updatedAt(booking.getUpdatedAt())
            .build();
            
        return response;
    }

    public List<BookingResponse> getAllBooking (){
        List<Booking> bookings = bookingRepository.findAll();
        return bookings.stream().map(this::convertToResponse).toList();
    }

    public List<BookingResponse> getFilteredBookings(
        String flightNumber,
        String status,
        String searchQuery
    ) {
        List<Booking> bookings = bookingRepository.findAll();
        String token = jwtUtils.getTokenFromContext();
        if(roleService.isCustomer(token)){
            bookings = bookingRepository.findByUserId(jwtUtils.getIdFromJwtToken(token));
        }
        Integer statusInt = mapStringToStatus(status);

        return bookings.stream()
            .filter(b -> flightNumber == null || 
                b.getFlight().getId().toLowerCase().contains(flightNumber.toLowerCase())
            )
            .filter(b -> statusInt == null || 
                b.getStatus() == statusInt
            )
            .filter(b -> searchQuery == null ||
                b.getContactEmail().toLowerCase().contains(searchQuery.toLowerCase()) ||
                b.getId().toString().contains(searchQuery.toLowerCase())
            )
            .map(this::convertToResponse)
            .toList();
    }


    public BookingResponse getBookingById(UUID id){
        return convertToResponse(bookingRepository.findById(id).orElse(null));

    }

    public BookingResponse createBooking(BookingRequest request) {
        String token = jwtUtils.getTokenFromContext();
        if (token == null) {
            throw new RuntimeException("Authorization token not found. User not authenticated.");
        }
        Flight flight = flightRepository.findById(request.getFlightId())
            .orElseThrow(() -> new EntityNotFoundException("Flight not found with ID: " + request.getFlightId()));

        ClassFlight classFlight = classFlightRepository.findById(request.getClassFlight())
            .orElseThrow(() -> new EntityNotFoundException("Flight class not found with ID: " + request.getClassFlight()));
        
        if(flight.getStatus()!=1){
            throw new IllegalStateException("Only flight scheduled that can be booked");
        }
        List<Passenger> passengers = request.getPassengerId().stream()
            .map(id -> passengerRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Passenger not found with ID: " + id)))
            .collect(Collectors.toList());
        if (passengers.size() > 10) {
            throw new IllegalStateException("Maximum passenger count is 10.");
        }
        if (passengers.size() > classFlight.getAvailableSeats()) {
            throw new IllegalStateException("Not enough available seats for this class.");
        }
        List<PassengerRequest> passengerList = request.getSeatPassanger();

        for (Passenger p : passengers) {
            boolean alreadyBookedSameFlight = p.getBookings().stream()
                .anyMatch(b -> b.getFlight().getId().equals(flight.getId()) && Boolean.FALSE.equals(b.getIsDeleted()));
            if (alreadyBookedSameFlight) {
                throw new IllegalStateException("Passenger " + p.getFullname() + " already has an active booking on this flight.");
            }
        }
        String ticketNumber = generateBookingCode(flight);
        Booking booking = Booking.builder()
            .userId(jwtUtils.getIdFromJwtToken(token))
            .id(UUID.randomUUID())
            .flight(flight)
            .ticketNumber(ticketNumber)
            .classFlight(classFlight)
            .contactEmail(request.getContactEmail())
            .contactPhone(request.getContactPhone())
            .passengerCount(passengers.size())
            .status(0)
            .totalPrice(classFlight.getPrice() * passengers.size())
            .isDeleted(false)
            .passengers(passengers)
            .build();
        bookingRepository.save(booking);
        passengerService.updateSeatAssignment(passengerList);
        String customerId = booking.getUserId().toString(); 
        Long amount = (long) Math.round(booking.getTotalPrice());
        Map<String, Object> billPayload = Map.of(
            "customerId", customerId,
            "serviceName", "Flight", 
            "serviceReferenceId", booking.getId().toString(),
            "description", "Flight Booking " + booking.getTicketNumber() + " from " + flight.getOriginAirportCode() + " to " + flight.getDestinationAirportCode(),
            "amount", amount
        );
        BillResponseDTO billResponse = externalApiService.createBill(billPayload);
        if (billResponse == null) {
            System.err.println("CRITICAL: Failed to create bill for booking: " + booking.getId());
        }
        return convertToResponse(booking);
    }

    public BookingResponse updateBooking(UUID bookingId, BookingRequest request) {
        Booking existing = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new EntityNotFoundException("Booking not found with ID: " + bookingId));

        if (Boolean.TRUE.equals(existing.getIsDeleted())) {
            throw new IllegalStateException("Cannot update a cancelled booking.");
        }

        Flight newFlight = flightRepository.findById(request.getFlightId())
            .orElseThrow(() -> new EntityNotFoundException("Flight not found with ID: " + request.getFlightId()));
        if(newFlight.getStatus()!=1 || newFlight.getStatus()!=4){
            throw new IllegalStateException("Cannot update a rescheduled, in flight, and finished booking.");
        }

        ClassFlight newClassFlight = classFlightRepository.findById(request.getClassFlight())
            .orElseThrow(() -> new EntityNotFoundException("Flight class not found with ID: " + request.getClassFlight()));

        List<Passenger> newPassengers = request.getPassengerId().stream()
            .map(id -> passengerRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Passenger not found with ID: " + id)))
            .collect(Collectors.toList());

        for (Passenger p : newPassengers) {
            boolean alreadyBookedSameFlight = p.getBookings().stream()
                .anyMatch(b -> b.getFlight().getId().equals(newFlight.getId())
                    && !b.getId().equals(bookingId) // Abaikan booking ini
                    && Boolean.FALSE.equals(b.getIsDeleted()));
            if (alreadyBookedSameFlight) {
                throw new IllegalStateException("Passenger " + p.getFullname() + " already has an active booking on the new flight.");
            }
        }
        
        Set<UUID> newPassengerIdSet = newPassengers.stream().map(Passenger::getId).collect(Collectors.toSet());
        
        List<Passenger> oldPassengers = existing.getPassengers();
        
        for (Passenger oldPassenger : oldPassengers) {
            if (!newPassengerIdSet.contains(oldPassenger.getId())) {
                passengerService.unbookAllSeatsForFlight(oldPassenger, existing.getFlight()); 
            }
        }
        existing.setFlight(newFlight);
        existing.setClassFlight(newClassFlight);
        existing.setPassengers(newPassengers); 
        existing.setPassengerCount(newPassengers.size());
        existing.setContactEmail(request.getContactEmail());
        bookingRepository.save(existing);
        
        passengerService.updateSeatAssignment(request.getSeatPassanger());
        
        return convertToResponse(existing);
    }

    public BookingResponse deleteBooking(UUID bookingId, boolean isFlightDeleted) {
        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new RuntimeException("Deletion failed: Booking with ID " + bookingId + " not found."));
        if (Boolean.TRUE.equals(booking.getIsDeleted())) {
            throw new IllegalStateException("Cancellation failed: Booking with ID " + bookingId + " is already deleted.");
        }
        if(booking.getStatus()==3){
            throw new IllegalStateException("Booking with resheduled status can not be cancelled.");
        }

        Flight flight = booking.getFlight();
        if (flight.getStatus() == 2) {
           throw new IllegalStateException("Cannot cancel booking. The associated flight is currently in progress (in flight).");
        }
        if (flight.getStatus() == 3) {
            throw new IllegalStateException("Cannot cancel booking. The associated flight has already finished.");
        }
        if (!isFlightDeleted) {
            if (booking.getPassengers() != null) {
                for (Passenger passenger : booking.getPassengers()) {
                    List<Seat> seatsInFlight = seatRepository.findByPassengerAndClassFlight_Flight(passenger, flight);

                    for (Seat seat : seatsInFlight) {
                        seat.setPassenger(null);
                        seat.setIsBooked(false);
                        seatRepository.save(seat);
                    }
                }
            }
        }

        booking.setIsDeleted(true);
        booking.setUpdatedAt(LocalDateTime.now());
        bookingRepository.save(booking);
        return convertToResponse(booking);
    }

    public void updateStatus(UUID id){
        Booking booking = bookingRepository.findById(id).orElse(null);
        if(booking == null){
            throw new IllegalStateException("Cannot find booking with ID " + id + ".");
        }
        if(booking.getIsDeleted()==true){
            throw new IllegalStateException("Cannot update status cancelled booking with ID " + booking.getId() + ".");
        }
        if(booking.getStatus()==1){
            throw new IllegalStateException("Cannot update status paid booking with ID " + booking.getId() + ".");
        }
        booking.setStatus(1);
        bookingRepository.save(booking);
    }

    public void deleteFlightBooking(String flightId){
        for(Booking booking : bookingRepository.findAll()){
            if(booking.getStatus()==1 || booking.getStatus()==3){
                throw new IllegalStateException("Cannot delete flight: There are active paid or rescheduled bookings associated with flight ID " + flightId + ".");
            }
            if(booking.getFlight().getId().equals(flightId) && !booking.getIsDeleted()){
                deleteBooking(booking.getId(), true);
            }
        }
    }

    public BookingStatistic getBookingStatistics(int month, int year) {
        LocalDateTime startDate = LocalDateTime.of(year, month, 1, 0, 0);
        LocalDateTime endDate = startDate.plusMonths(1).minusNanos(1);
        
        List<Booking> bookings = bookingRepository.findBookingsByCreationPeriodAndValidStatus(startDate, endDate); 

        Map<String, Double> revenueByFlightMap = bookings.stream()
            .collect(Collectors.groupingBy(
                booking -> booking.getFlight().getId(), 
                Collectors.summingDouble(Booking::getTotalPrice)
            ));
            
        double totalRevenue = revenueByFlightMap.values().stream().mapToDouble(Double::doubleValue).sum();
        
        List<FlightRevenue> revenueData = revenueByFlightMap.entrySet().stream()
            .map(entry -> new FlightRevenue(entry.getKey(), entry.getValue())) // Menggunakan Constructor DTO
            .collect(Collectors.toList()); // Menggunakan collect(Collectors.toList())

        FlightRevenue topFlight = revenueData.stream()
            .max(Comparator.comparingDouble(FlightRevenue::getRevenue))
            .orElse(new FlightRevenue("N/A", 0.0));
            
        // 5. Bangun Response
        return new BookingStatistic(
            bookings.size(), 
            totalRevenue, 
            topFlight.getFlightId(), 
            revenueData,
            String.format("%s %d", Month.of(month).toString(), year)
        );
    }
}
