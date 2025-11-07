package apap.ti._5.flight_2306165755_be.restservice;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import apap.ti._5.flight_2306165755_be.model.Flight;
import apap.ti._5.flight_2306165755_be.model.Passenger;
import apap.ti._5.flight_2306165755_be.model.Seat;
import apap.ti._5.flight_2306165755_be.repository.PassengerRepository;
import apap.ti._5.flight_2306165755_be.repository.SeatRepository;
import apap.ti._5.flight_2306165755_be.restdto.request.PassengerRequest;
import apap.ti._5.flight_2306165755_be.restdto.response.PassengerResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.SeatResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PassengerService {
    private final SeatService seatService;
    private final PassengerRepository passengerRepository;
    private final SeatRepository seatRepository;
    public PassengerResponse convertToResponse(Passenger passenger){
        List<SeatResponse> seatResponses = passenger.getSeatList().stream()
            .map(seatService::convertToResponse) 
            .collect(Collectors.toList());
        PassengerResponse response = PassengerResponse.builder()
        .id(passenger.getId())
        .fullname(passenger.getFullname())
        .gender(passenger.getGender())
        .birthDate(passenger.getBirthDate())
        .idPassport(passenger.getIdPassport())
        .seatList(seatResponses)
        .build();

        return response;
    }
    public void unbookAllSeatsForFlight(Passenger passenger, Flight flight) {
        // Cari semua kursi yang dimiliki penumpang ini dalam konteks penerbangan ini
        List<Seat> seatsToUnbook = seatRepository.findByPassengerAndClassFlight_Flight(passenger, flight); 

        for (Seat seat : seatsToUnbook) {
            seat.setPassenger(null);
            seat.setIsBooked(false);
            seatRepository.save(seat);
        }
    }

    public List<PassengerResponse> getAllPassangers(){
        return passengerRepository.findAll().stream().map(this::convertToResponse).toList();
    }

    public void updateSeatAssignment(List<PassengerRequest> requests) {
        
        // --- ITERASI: Memproses setiap permintaan penugasan kursi ---
        for (PassengerRequest request : requests) {
            
            Passenger passenger = passengerRepository.findById(request.getId())
                .orElseThrow(() -> new EntityNotFoundException("Passenger not found with ID: " + request.getId()));

            Integer newSeatId = request.getSeatId();
            if (newSeatId == null) {
                throw new IllegalArgumentException("New seat ID must be provided for passenger " + passenger.getFullname());
            }

            Seat newSeat = seatRepository.findById(newSeatId)
                .orElseThrow(() -> new EntityNotFoundException("New seat not found with ID: " + newSeatId));

            Flight flightContext = newSeat.getClassFlight().getFlight();
            
            List<Seat> oldSeatsInSameFlight = seatRepository.findByPassengerAndClassFlight_Flight(passenger, flightContext);
            
            for (Seat oldSeat : oldSeatsInSameFlight) {
                oldSeat.setPassenger(null);
                oldSeat.setIsBooked(false);
                seatRepository.save(oldSeat);
            } 

            if (newSeat.getIsBooked()) {
                throw new IllegalStateException("Seat " + newSeat.getSeatCode() + " is already booked.");
            }
            
            newSeat.setPassenger(passenger);
            newSeat.setIsBooked(true);
            seatRepository.save(newSeat);
        }
    }
}   
