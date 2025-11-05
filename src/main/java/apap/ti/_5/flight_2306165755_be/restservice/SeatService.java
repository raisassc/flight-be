package apap.ti._5.flight_2306165755_be.restservice;

import java.util.UUID;

import org.springframework.stereotype.Service;

import apap.ti._5.flight_2306165755_be.model.Passenger;
import apap.ti._5.flight_2306165755_be.model.Seat;
import apap.ti._5.flight_2306165755_be.repository.SeatRepository;
import apap.ti._5.flight_2306165755_be.restdto.response.SeatResponse;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SeatService {
    
    public SeatResponse convertToResponse(Seat seat) {
        Integer classFlightId = seat.getClassFlight() != null ? seat.getClassFlight().getId() : null;
        
        // 2. Ambil ID Passenger dengan Pengecekan Null
        UUID passengerId = null;
        if (seat.getPassenger() != null) {
            passengerId = seat.getPassenger().getId();
        }
        String status = seat.getIsBooked() != null && seat.getIsBooked() ? "BOOKED" : "AVAILABLE";

        return SeatResponse.builder()
            .id(seat.getId())
            .classFlightId(classFlightId)
            .passengerId(passengerId)
            .seatCode(seat.getSeatCode())
            .isBooked(seat.getIsBooked())
            .bookingStatus(status)
            .build();
    }

    // public void updateSeat(Integer id, Passenger passenger){
    //     Seat seat = seatRepository.findById(id).orElse(null);
    //     if(passenger==null){
    //         seat.setPassenger(null);
    //         seat.setIsBooked(false);
    //     } else {
    //         seat.setPassenger(passenger);
    //         seat.setIsBooked(true);
    //     }
    //     seatRepository.save(seat);
    // }
}
