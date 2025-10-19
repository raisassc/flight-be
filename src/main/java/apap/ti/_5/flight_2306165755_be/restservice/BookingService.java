package apap.ti._5.flight_2306165755_be.restservice;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;

import apap.ti._5.flight_2306165755_be.model.Booking;
import apap.ti._5.flight_2306165755_be.repository.BookingRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BookingService {
    private final BookingRepository bookingRepository;

    public int todaysBooking(){
        List<Booking> todaysBooking = bookingRepository.findAllByDate(LocalDate.now());
        return todaysBooking.size();
    }
}
