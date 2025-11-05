package apap.ti._5.flight_2306165755_be.restservice;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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
import apap.ti._5.flight_2306165755_be.restdto.response.BookingResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.PassengerResponse;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BookingService {
    private final BookingRepository bookingRepository;
    private final FlightRepository flightRepository;
    private final ClassFlightRepository classFlightRepository;
    private final PassengerRepository passengerRepository;
    private final PassengerService passengerService;
    private final SeatRepository seatRepository;
    public int todaysBooking(){
        List<Booking> todaysBooking = bookingRepository.findAllByDate(LocalDate.now());
        return todaysBooking.size();
    }

    private String mapStatusToString(int status) {
        switch (status) {
            case 0: return "Unpaid";
            case 1: return "Paid";
            case 2: return "Cancelled";
            case 3: return "Rescheduled";
            default: return "Unknown";
        }
    }

    public synchronized String generateBookingCode(Flight flight) {
        String flightId = flight.getId();
        String originCode = flight.getOriginAirportCode();
        String destinationCode = flight.getDestinationAirportCode();
        
        // Buat prefix yang menjadi dasar pencarian urutan
        String prefix = String.format("%s-%s-%s", flightId, originCode, destinationCode);

        // 💡 PERBAIKAN: Gunakan method repository yang baru dan lebih bersih
        Optional<String> lastSequenceOpt = bookingRepository.findMaxSequenceByPrefix(prefix);
        
        int lastSequenceNumber = 0;
        if (lastSequenceOpt.isPresent()) {
            try {
                // Pastikan nilai yang dikembalikan adalah angka, jika null atau kosong, akan tetap 0
                String sequenceStr = lastSequenceOpt.get();
                // Sequence seharusnya berupa string angka (misal: "001", "015")
                if (sequenceStr != null && !sequenceStr.trim().isEmpty()) {
                    lastSequenceNumber = Integer.parseInt(sequenceStr.trim());
                }
            } catch (NumberFormatException e) {
                 // JIKA TERJADI ERROR DI SINI, berarti data di DB sudah corrupt.
                 // Untuk sementara, kita log dan lanjut dengan sequence 0.
                 System.err.println("Error parsing sequence number: " + e.getMessage());
            }
        }

        int newSequence = lastSequenceNumber + 1;
        String newSequenceStr = String.format("%03d", newSequence); // Format menjadi 001, 002, dst.
        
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
            
            // Flight Details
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
            
            .passengerCount(booking.getPassengerCount()) // Menggunakan hitungan dari repository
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

    public BookingResponse getBookingById(String id){
        return convertToResponse(bookingRepository.findById(id).orElse(null));

    }

    public BookingResponse createBooking(BookingRequest request) {
        Flight flight = flightRepository.findById(request.getFlightId())
            .orElseThrow(() -> new RuntimeException("Flight not found"));

        ClassFlight classFlight = classFlightRepository.findById(request.getClassFlight())
            .orElseThrow(() -> new RuntimeException("ClassFlight not found"));

        // Ambil semua passenger
        List<Passenger> passengers = request.getPassengerId().stream()
            .map(id -> passengerRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Passenger not found: " + id)))
            .collect(Collectors.toList());

        List<PassengerRequest> passengerList = request.getSeatPassanger();

        // 🚫 Validasi: Passenger tidak boleh punya booking aktif di flight yang sama
        for (Passenger p : passengers) {
            boolean alreadyBookedSameFlight = p.getBookings().stream()
                .anyMatch(b -> b.getFlight().getId().equals(flight.getId()) && Boolean.FALSE.equals(b.getIsDeleted()));
            if (alreadyBookedSameFlight) {
                throw new IllegalStateException("Passenger " + p.getFullname() + " sudah memiliki booking di flight ini.");
            }
        }

        String newBookingId = generateBookingCode(flight);
        // 🧾 Buat booking baru
        Booking booking = Booking.builder()
            .id(newBookingId)
            .flight(flight)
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
        return convertToResponse(booking);
    }

    public BookingResponse updateBooking(String bookingId, BookingRequest request) {
        Booking existing = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new RuntimeException("Booking not found"));

        if (Boolean.TRUE.equals(existing.getIsDeleted())) {
            throw new IllegalStateException("Cannot update deleted booking.");
        }

        Flight newFlight = flightRepository.findById(request.getFlightId())
            .orElseThrow(() -> new RuntimeException("Flight not found"));

        ClassFlight newClassFlight = classFlightRepository.findById(request.getClassFlight())
            .orElseThrow(() -> new RuntimeException("ClassFlight not found"));

        List<Passenger> newPassengers = request.getPassengerId().stream()
            .map(id -> passengerRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Passenger not found: " + id)))
            .collect(Collectors.toList());

        // Validasi ulang untuk flight baru
        for (Passenger p : newPassengers) {
            boolean alreadyBookedSameFlight = p.getBookings().stream()
                .anyMatch(b -> b.getFlight().getId().equals(newFlight.getId())
                    && !b.getId().equals(bookingId)
                    && Boolean.FALSE.equals(b.getIsDeleted()));
            if (alreadyBookedSameFlight) {
                throw new IllegalStateException("Passenger " + p.getFullname() + " sudah punya booking di flight ini.");
            }
        }

        existing.setFlight(newFlight);
        existing.setClassFlight(newClassFlight);
        existing.setPassengers(newPassengers);
        existing.setPassengerCount(newPassengers.size());
        existing.setContactEmail(request.getContactEmail());
        existing.setContactPhone(request.getContactPhone());
        existing.setTotalPrice(newClassFlight.getPrice() * newPassengers.size());
        existing.setUpdatedAt(LocalDateTime.now());

        bookingRepository.save(existing);
        passengerService.updateSeatAssignment(request.getSeatPassanger());
        return convertToResponse(existing);
    }

    public BookingResponse deleteBooking(String bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new RuntimeException("Booking not found"));

        if (Boolean.TRUE.equals(booking.getIsDeleted())) {
            throw new IllegalStateException("Booking already deleted.");
        }

        // 🧩 Undo seat assignment untuk semua passenger di flight ini
        Flight flight = booking.getFlight();

        for (Passenger passenger : booking.getPassengers()) {
            List<Seat> seatsInFlight = seatRepository.findByPassengerAndClassFlight_Flight(passenger, flight);

            for (Seat seat : seatsInFlight) {
                seat.setPassenger(null);
                seat.setIsBooked(false);
                seatRepository.save(seat);
            }
        }

        // 🚫 Tandai booking sebagai deleted
        booking.setIsDeleted(true);
        booking.setUpdatedAt(LocalDateTime.now());
        bookingRepository.save(booking);
        return(convertToResponse(booking));
    }
}
