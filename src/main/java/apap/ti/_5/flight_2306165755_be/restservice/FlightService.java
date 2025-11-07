package apap.ti._5.flight_2306165755_be.restservice;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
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
import jakarta.persistence.EntityNotFoundException;

@Service
@RequiredArgsConstructor
public class FlightService {
    private final FlightRepository flightRepository;
    private final AirlineRepository airlineRepository;
    private final AirplaneRepository airplaneRepository;
    private final ClassFlightService classFlightService;
    private final BookingService bookingService;

    public void updateStatus(List<Flight> flights){
        for(Flight flight : flights){
            if(LocalDateTime.now().isAfter(flight.getDepartureTime()) && LocalDateTime.now().isBefore(flight.getArrivalTime())){
                flight.setStatus(2);
                flightRepository.save(flight);
            } else if(LocalDateTime.now().isAfter(flight.getArrivalTime())){
                flight.setStatus(3);
                flightRepository.save(flight);
            } 
        }
    }

    public int activeFlights(){
        List<Flight> activeFlight = flightRepository.findActiveFlights();
        return activeFlight.size();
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
            if(flight.getAirplane().equals(airplane) && (flight.getArrivalTime().isAfter(departureTime))){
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

            // FIX: Pastikan String yang didapat BUKAN NULL dan BUKAN STRING KOSONG
            if (sequenceStr != null && !sequenceStr.trim().isEmpty()) {
                try {
                    lastSequenceNumber = Integer.parseInt(sequenceStr.trim());
                } catch (NumberFormatException e) {
                    // Biarkan lastSequenceNumber = 0 jika parsing gagal
                    System.err.println("Error parsing sequence: " + e.getMessage());
                }
            }
        }

        int newSequence = lastSequenceNumber + 1; 
        String newSequenceStr = String.format("%03d", newSequence); 
        
        return airplaneId + "-" + newSequenceStr;
    }

    public List<FlightResponse> getAllFlights(){
        List<Flight> flights = flightRepository.findAll();
        updateStatus(flights);
        return flights.stream().map(this::convertToResponse).toList();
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
        
        // 1. Validasi Status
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
            existingFlight.setStatus(4); // Status 4: Delayed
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

        // 1. Validasi Status Pembatalan
        if (existingFlight.getStatus() == 5 || existingFlight.getStatus() == 3) {
            throw new IllegalStateException("Penerbangan ini tidak dapat dibatalkan.");
        }
        classFlightService.unbookAllSeats(flightId);
        // 3. Terapkan Pembatalan pada Flight
        existingFlight.setStatus(5);      // Status 5: Cancelled
        existingFlight.setIsDeleted(true); // IsDeleted = true
        bookingService.deleteFlightBooking(flightId);
        // 4. Simpan perubahan ke database
        Flight cancelledFlight = flightRepository.save(existingFlight);

        return convertToResponse(cancelledFlight);
    }

    public FlightResponse getFlight(String id) {
        Flight flight = flightRepository.findById(id).orElse(null);
        return convertToResponse(flight);
    }
}
