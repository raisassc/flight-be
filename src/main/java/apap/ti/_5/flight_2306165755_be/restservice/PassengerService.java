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

    public List<PassengerResponse> getAllPassangers(){
        return passengerRepository.findAll().stream().map(this::convertToResponse).toList();
    }

    public void updateSeatAssignment(List<PassengerRequest> requests) {
        
        // --- ITERASI: Memproses setiap permintaan penugasan kursi ---
        for (PassengerRequest request : requests) {
            
            // 1. Fetch Passenger (Wajib ada)
            Passenger passenger = passengerRepository.findById(request.getId())
                .orElseThrow(() -> new EntityNotFoundException("Passenger not found with ID: " + request.getId()));

            // 2. Fetch Kursi Baru (Wajib ada)
            Integer newSeatId = request.getSeatId();
            if (newSeatId == null) {
                throw new IllegalArgumentException("New seat ID must be provided for passenger " + passenger.getFullname());
            }

            Seat newSeat = seatRepository.findById(newSeatId)
                .orElseThrow(() -> new EntityNotFoundException("New seat not found with ID: " + newSeatId));

            // 3. Dapatkan Context Flight untuk Unbooking Logic
            Flight flightContext = newSeat.getClassFlight().getFlight();
            
            // 4. UNBOOK KURSI LAMA (dalam penerbangan yang sama)
            // Cari kursi lama yang ditempati oleh penumpang ini UNTUK FLIGHT YANG SAMA
            List<Seat> oldSeatsInSameFlight = seatRepository.findByPassengerAndClassFlight_Flight(passenger, flightContext);
            
            for (Seat oldSeat : oldSeatsInSameFlight) {
                // Unbook kursi lama
                oldSeat.setPassenger(null);
                oldSeat.setIsBooked(false);
                seatRepository.save(oldSeat);
            } 

            // 5. VALIDASI & BOOK KURSI BARU
            if (newSeat.getIsBooked()) {
                throw new IllegalStateException("Seat " + newSeat.getSeatCode() + " is already booked.");
            }
            
            newSeat.setPassenger(passenger);
            newSeat.setIsBooked(true);
            seatRepository.save(newSeat);
        }
    }
}   
