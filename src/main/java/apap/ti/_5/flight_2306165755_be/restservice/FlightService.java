package apap.ti._5.flight_2306165755_be.restservice;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import apap.ti._5.flight_2306165755_be.model.Airline;
import apap.ti._5.flight_2306165755_be.model.Airplane;
import apap.ti._5.flight_2306165755_be.model.Booking;
import apap.ti._5.flight_2306165755_be.model.ClassFlight;
import apap.ti._5.flight_2306165755_be.model.Flight;
import apap.ti._5.flight_2306165755_be.repository.AirlineRepository;
import apap.ti._5.flight_2306165755_be.repository.AirplaneRepository;
import apap.ti._5.flight_2306165755_be.repository.ClassFlightRepository;
import apap.ti._5.flight_2306165755_be.repository.FlightRepository;
import lombok.RequiredArgsConstructor;
import apap.ti._5.flight_2306165755_be.restdto.request.ClassFlightRequest;
import apap.ti._5.flight_2306165755_be.restdto.request.FlightAddRequest;
import apap.ti._5.flight_2306165755_be.restdto.response.AirplaneResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.FlightResponse;
import apap.ti._5.flight_2306165755_be.security.jwt.JwtUtils;
import jakarta.persistence.EntityNotFoundException;

@Service
@RequiredArgsConstructor
public class FlightService {
    private final FlightRepository flightRepository;
    private final AirlineRepository airlineRepository;
    private final AirplaneRepository airplaneRepository;
    private final ClassFlightService classFlightService;
    private final BookingService bookingService;
    private final RoleService roleService;
    private final JwtUtils jwtUtils;

    public void updateStatus(List<Flight> flights){
        List<Flight> flightsToUpdate = new ArrayList<>(); 

        for(Flight flight : flights){
            int currentStatus = flight.getStatus();
            int newStatus = currentStatus;
            if (currentStatus != 3 && currentStatus != 5) { 
                if(LocalDateTime.now().isAfter(flight.getArrivalTime())){
                    newStatus = 3;
                } 
                else if(LocalDateTime.now().isAfter(flight.getDepartureTime()) && LocalDateTime.now().isBefore(flight.getArrivalTime())){
                    newStatus = 2;
                }
            }
            if (newStatus != currentStatus) {
                flight.setStatus(newStatus);
                flightsToUpdate.add(flight); 
            }
        }
        if (!flightsToUpdate.isEmpty()) {
            flightRepository.saveAll(flightsToUpdate); 
        }
    }

    public int activeFlightsToday() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfDay = now.toLocalDate().atStartOfDay();
        LocalDateTime endOfNextDay = startOfDay.plusDays(1);
        List<Flight> activeFlights = flightRepository.findActiveFlightsToday(startOfDay, endOfNextDay);
        return activeFlights.size();
    }
    public String calculateDurationString(LocalDateTime departure, LocalDateTime arrival) {
        if (departure == null || arrival == null || arrival.isBefore(departure)) {
            return "Invalid Time";
        }
        
        Duration duration = Duration.between(departure, arrival);
        
        long totalMinutes = duration.toMinutes();
        long hours = totalMinutes / 60;
        long minutes = totalMinutes % 60;
        
        return String.format("%dh %dm", hours, minutes);
    }
    public String status (int status){
        if(status==1){
            return "Scheduled";
        } else if (status==2){
            return "In Flight";
        } else if (status==3){
            return "Finished";
        } else if (status==4){
            return "Delayed";
        } else if (status==5){
            return "Cancelled";
        } return null;
    }
    public FlightResponse convertToResponse(Flight flight){
        if (flight == null) {
        return null;
        }
        FlightResponse response = FlightResponse.builder()
        .id(flight.getId())
        .airline(flight.getAirline().getName())
        .airplane(flight.getAirplane().getId())
        .originAirportCode(flight.getOriginAirportCode())
        .destinationAirportCode(flight.getDestinationAirportCode())
        .arrivalTime(flight.getArrivalTime())
        .departureTime(flight.getDepartureTime())
        .terminal(flight.getTerminal())
        .gate(flight.getGate())
        .baggageAllowance(flight.getBaggageAllowance())
        .facilities(flight.getFacilities())
        .status(status(flight.getStatus()))
        .classes(flight.getClasses().stream().map(classFlightService::convertToResponse).toList())
        .duration(calculateDurationString(flight.getDepartureTime(),flight.getArrivalTime()))
        .build();

        return response;
    }

    public Flight checkAnotherFlight (Airplane airplane, LocalDateTime departureTime){
        for(Flight flight : flightRepository.findActiveFlights()){
            if(flight.getAirplane().equals(airplane) && (flight.getArrivalTime().isAfter(departureTime)) && (flight.getDepartureTime().isBefore(departureTime))){
                return flight;
            }
        }
        return null;
    }

    public synchronized String generateNewFlightId(Airplane airplane) {
        String airplaneId = airplane.getId(); 
        Optional<String> lastSequenceOpt = flightRepository.findMaxSequenceByAirplaneId(airplaneId);
        
        int lastSequenceNumber = 0;
        
        if (lastSequenceOpt.isPresent()) {
            String sequenceStr = lastSequenceOpt.get();
            if (sequenceStr != null && !sequenceStr.trim().isEmpty()) {
                try {
                    lastSequenceNumber = Integer.parseInt(sequenceStr.trim());
                } catch (NumberFormatException e) {
                    System.err.println("Error parsing sequence: " + e.getMessage());
                }
            }
        }

        int newSequence = lastSequenceNumber + 1; 
        String newSequenceStr = String.format("%03d", newSequence); 
        
        return airplaneId + "-" + newSequenceStr;
    }

    public List<FlightResponse> getAllFlights(
        String airline,
        String origin,
        String destination,
        String status,
        Boolean isDeleted,
        String search
    ){
        String token = jwtUtils.getTokenFromContext();
        List<Flight> flights = flightRepository.findAll();
        updateStatus(flights);
        Boolean isDeletedFilter = roleService.isCustomer(token) ? null : isDeleted;
        return flights.stream()
        .filter(f -> {
                if (isDeletedFilter == null) {
                    return f.getIsDeleted()== false;
                } else {
                    return true;
                }
            })
        .filter(f -> airline == null || 
                     f.getAirline().getName().toLowerCase().contains(airline.toLowerCase()))
        .filter(f -> origin == null || f.getOriginAirportCode().toLowerCase().contains(origin.toLowerCase()))
        .filter(f -> destination == null ||
                     f.getDestinationAirportCode().toLowerCase().contains(destination.toLowerCase()))
        .filter(f -> status == null ||
                     this.status(f.getStatus()).equalsIgnoreCase(status))
        .filter(f -> {
            if (search == null) return true;
            String s = search.toLowerCase();
            return f.getId().toLowerCase().contains(s)
                || f.getAirline().getName().toLowerCase().contains(s);
        })
        .map(this::convertToResponse)
        .toList();
    }

    public FlightResponse createFlights(FlightAddRequest request){
        
        Airline airline = airlineRepository.findById(request.getAirlineId()).orElse(null);
        Airplane airplane = airplaneRepository.findByIdAndIsDeletedIsFalse(request.getAirplaneId()).orElse(null);
        
        if (airplane == null) {
            throw new RuntimeException("Airplane not found or deleted");
        }
        
        Flight anotherFlight = checkAnotherFlight(airplane, request.getDepartureTime());
        
        if (anotherFlight == null) {
            Flight flight = new Flight();
            String newFlightId = generateNewFlightId(airplane);
            flight.setId(newFlightId); 
            
            flight.setAirline(airline);
            flight.setAirplane(airplane);
            flight.setDepartureTime(request.getDepartureTime());
            flight.setArrivalTime(request.getArrivalTime());
            flight.setOriginAirportCode(request.getOriginAirport()); 
            flight.setDestinationAirportCode(request.getDestinationAirport()); 
            flight.setTerminal(request.getTerminal()); 
            flight.setGate(request.getGate()); 
            flight.setBaggageAllowance(request.getBaggageAllowance()); 
            flight.setFacilities(request.getFacilities().toString()); 
            flight.setStatus(1); 
            flight.setIsDeleted(false); 
            flight.setClasses(new ArrayList<ClassFlight>());
            flight.setCreatedAt(LocalDateTime.now());
            flight.setUpdatedAt(LocalDateTime.now());
            Flight savedFlight = flightRepository.save(flight);
            try {
                classFlightService.createClassFlights(savedFlight, request.getClasses()); 
                return convertToResponse(savedFlight);
            
            } catch (Exception e) {
                try {
                    flightRepository.delete(savedFlight); 
                    System.out.println("Manual Rollback: Flight " + savedFlight.getId() + " deleted due to class creation failure.");
                } catch (Exception rollbackException) {
                    System.err.println("FATAL: Failed to delete unsaved Flight during rollback.");
                }
                throw new RuntimeException("Flight creation failed: " + e.getMessage(), e);
            }
        } else {
            throw new IllegalStateException("Another flight is active on this airplane.");
        }

    }
        
    public FlightResponse updateFlight(String flightId, FlightAddRequest request) {
        
        Flight existingFlight = flightRepository.findById(flightId)
            .orElseThrow(() -> new EntityNotFoundException("Flight not found with ID: " + flightId));
        
        if (existingFlight.getIsDeleted()) {
            throw new IllegalStateException("Cannot update a flight that is deleted.");
        }

        if (existingFlight.getStatus() == 5 || existingFlight.getStatus() == 3 || existingFlight.getStatus() == 2) { 
            throw new IllegalStateException("Cannot update a flight that is cancelled, finished, or currently in flight.");
        }
        
        LocalDateTime oldDepartureTime = existingFlight.getDepartureTime();
        existingFlight.setDepartureTime(request.getDepartureTime());
        existingFlight.setArrivalTime(request.getArrivalTime());
        existingFlight.setTerminal(request.getTerminal());
        existingFlight.setGate(request.getGate());

        existingFlight.setFacilities(String.join(", ", request.getFacilities())); 
        existingFlight.setBaggageAllowance(request.getBaggageAllowance());
        existingFlight.setUpdatedAt(LocalDateTime.now());

        if (existingFlight.getStatus() == 1 && existingFlight.getDepartureTime().isAfter(oldDepartureTime)) {
            existingFlight.setStatus(4); 
        }
        List<ClassFlightRequest> newClasses = new ArrayList<>();
        List<ClassFlightRequest> updateClasses = new ArrayList<>();
        
        for (ClassFlightRequest classRequest : request.getClasses()) {
            if (classRequest.getId() == null) {
                newClasses.add(classRequest);
            } else {
                updateClasses.add(classRequest);
            }
        }
        
        existingFlight.getClasses().clear();
        classFlightService.createClassFlights(existingFlight, newClasses);
        classFlightService.updateFlightClasses(existingFlight.getId(), updateClasses);

        Flight updatedFlight = flightRepository.save(existingFlight);
        
        return convertToResponse(updatedFlight);
    }

    public FlightResponse cancelFlight(String flightId) {
    
        Flight existingFlight = flightRepository.findById(flightId)
            .orElseThrow(() -> new EntityNotFoundException("Flight not found with ID: " + flightId));

        if (existingFlight.getStatus() != 1 && existingFlight.getStatus() != 4) {
            throw new IllegalStateException("Flight hanya bisa dibatalkan jika Scheduled atau Delayed.");
        }
        existingFlight.setStatus(5);  
        existingFlight.setIsDeleted(true); 
        bookingService.deleteFlightBooking(flightId);
        Flight cancelledFlight = flightRepository.save(existingFlight);

        return convertToResponse(cancelledFlight);
    }

    public FlightResponse getFlight(String id) {
        Flight flight = flightRepository.findById(id)
            .filter(f -> !f.getIsDeleted()) 
            .orElseThrow(() -> new RuntimeException("Flight not found or has been deleted"));

        return convertToResponse(flight);
    }
}
