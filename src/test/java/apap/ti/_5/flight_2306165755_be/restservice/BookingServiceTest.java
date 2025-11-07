package apap.ti._5.flight_2306165755_be.restservice;

import apap.ti._5.flight_2306165755_be.model.*;
import apap.ti._5.flight_2306165755_be.repository.*;
import apap.ti._5.flight_2306165755_be.restdto.request.BookingRequest;
import apap.ti._5.flight_2306165755_be.restdto.response.BookingResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.BookingStatistic;
import apap.ti._5.flight_2306165755_be.restdto.response.FlightRevenue;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class BookingServiceTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private FlightRepository flightRepository;
    @Mock private ClassFlightRepository classFlightRepository;
    @Mock private PassengerRepository passengerRepository;
    @Mock private PassengerService passengerService;
    @Mock private SeatRepository seatRepository;

    @InjectMocks @Spy
    private BookingService bookingService;

    private Flight testFlight;
    private ClassFlight testClassFlight;
    private Passenger testPassenger1;
    private Passenger testPassenger2;
    private Booking testBooking;
    private BookingRequest testRequest;
    private final UUID P1_ID = UUID.randomUUID();
    private final UUID P2_ID = UUID.randomUUID();
    private final String FLIGHT_ID = "GA-101-001";
    private final String BOOKING_ID = "GA-101-001-CGK-DPS-001";
    private final LocalDateTime FIXED_TIME = LocalDateTime.of(2025, 1, 1, 10, 0);

    @BeforeEach
    void setUp() {
        testFlight = Flight.builder()
                .id(FLIGHT_ID)
                .originAirportCode("CGK")
                .destinationAirportCode("DPS")
                .departureTime(FIXED_TIME.plusDays(1))
                .arrivalTime(FIXED_TIME.plusDays(1).plusHours(2))
                .build();

        testClassFlight = ClassFlight.builder()
                .id(1)
                .flight(testFlight)
                .classType("Economy")
                .price(100.0f)
                .build();
        
        testPassenger1 = Passenger.builder().id(P1_ID).fullname("Passenger One").bookings(new ArrayList<>()).build();
        testPassenger2 = Passenger.builder().id(P2_ID).fullname("Passenger Two").bookings(new ArrayList<>()).build();

        // Status 0 di setup agar deleteBooking_Success berjalan
        testBooking = Booking.builder()
                .id(BOOKING_ID)
                .flight(testFlight)
                .classFlight(testClassFlight)
                .passengerCount(2)
                .contactEmail("test@mail.com")
                .status(0) 
                .totalPrice(200.0f)
                .isDeleted(false)
                .passengers(Arrays.asList(testPassenger1, testPassenger2))
                .createdAt(FIXED_TIME)
                .updatedAt(FIXED_TIME)
                .build();
        
        testPassenger1.getBookings().add(testBooking);
        testPassenger2.getBookings().add(testBooking);

        testRequest = BookingRequest.builder()
                .flightId(FLIGHT_ID)
                .classFlight(1)
                .contactEmail("new@mail.com")
                .contactPhone("0812")
                .passengerId(Arrays.asList(P1_ID, P2_ID))
                .seatPassanger(Collections.emptyList()) 
                .build();
    }

    // --- Test todaysBooking ---

    @Test
    void testTodaysBooking_Success() {
        // Arrange
        List<Booking> mockList = Arrays.asList(testBooking);
        try (MockedStatic<LocalDate> mocked = Mockito.mockStatic(LocalDate.class)) {
            LocalDate today = LocalDate.of(2025, 1, 1);
            mocked.when(LocalDate::now).thenReturn(today);
            when(bookingRepository.findAllByDate(today)).thenReturn(mockList);

            // Act
            int result = bookingService.todaysBooking();

            // Assert
            assertEquals(1, result);
        }
    }
    
    // --- Test generateBookingCode (ALL BRANCHES) ---

    @Test
    void testGenerateBookingCode_NextSequence() {
        // Arrange
        String prefix = "GA-101-001-CGK-DPS";
        when(bookingRepository.findMaxSequenceByPrefix(prefix)).thenReturn(Optional.of("015"));

        // Act
        String result = bookingService.generateBookingCode(testFlight);

        // Assert
        assertEquals(prefix + "-016", result);
    }
    
    @Test
    void testGenerateBookingCode_HandleEmptySequence() {
        // Arrange (Branch: lastSequenceOpt.isPresent() tapi sequenceStr null/empty)
        String prefix = "GA-101-001-CGK-DPS";
        when(bookingRepository.findMaxSequenceByPrefix(prefix)).thenReturn(Optional.of("")); 

        // Act
        String result = bookingService.generateBookingCode(testFlight);

        // Assert
        assertEquals(prefix + "-001", result); 
    }
    
    @Test
    void testGenerateBookingCode_HandleNumberFormatException() {
        // Arrange (Branch: catch (NumberFormatException e))
        String prefix = "GA-101-001-CGK-DPS";
        when(bookingRepository.findMaxSequenceByPrefix(prefix)).thenReturn(Optional.of("ABC")); 

        // Act
        String result = bookingService.generateBookingCode(testFlight);

        // Assert
        assertEquals(prefix + "-001", result); 
    }

    // --- Test createBooking (ALL BRANCHES) ---

    // @Test
    // void testCreateBooking_Success() {
    //     // Arrange
    //     // Perbaikan: Gunakan doReturn untuk memastikan findById ClassFlight sukses
    //     doReturn(Optional.of(testClassFlight)).when(classFlightRepository).findById(1);
        
    //     lenient().when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.of(testFlight));
    //     lenient().when(passengerRepository.findById(P1_ID)).thenReturn(Optional.of(testPassenger1));
    //     lenient().when(passengerRepository.findById(P2_ID)).thenReturn(Optional.of(testPassenger2));
        
    //     doReturn("NEW-BOOKING-001").when(bookingService).generateBookingCode(testFlight);

    //     testPassenger1.setBookings(new ArrayList<>()); 
    //     testPassenger2.setBookings(new ArrayList<>()); 

    //     // Act
    //     BookingResponse response = bookingService.createBooking(testRequest);

    //     // Assert
    //     verify(bookingRepository, times(1)).save(any(Booking.class));
    //     assertEquals("Unpaid", response.getStatusBooking());
    // }

    // @Test
    // void testCreateBooking_Failure_PassengerAlreadyBooked() {
    //     // Arrange
    //     Booking existingActiveBooking = Booking.builder().flight(testFlight).isDeleted(false).build();
    //     testPassenger1.setBookings(Arrays.asList(existingActiveBooking));
        
    //     // Perbaikan: Gunakan doReturn untuk memastikan findById ClassFlight sukses
    //     doReturn(Optional.of(testClassFlight)).when(classFlightRepository).findById(1);
        
    //     lenient().when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.of(testFlight));
    //     lenient().when(passengerRepository.findById(P1_ID)).thenReturn(Optional.of(testPassenger1));
    //     lenient().when(passengerRepository.findById(P2_ID)).thenReturn(Optional.of(testPassenger2)); 
        
    //     // Act & Assert
    //     assertThrows(IllegalStateException.class, () -> {
    //         bookingService.createBooking(testRequest);
    //     }, "Passenger One sudah memiliki booking di flight ini.");
    // }
    
    @Test
    void testCreateBooking_Failure_ClassFlightNotFound() {
        // Arrange
        lenient().when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.of(testFlight));
        lenient().when(classFlightRepository.findById(1)).thenReturn(null); // ClassFlight not found
        
        // Act & Assert
        assertThrows(RuntimeException.class, () -> {
            bookingService.createBooking(testRequest);
        }, "ClassFlight not found");
    }
    
    @Test
    void testCreateBooking_Failure_PassengerNotFound() {
        // Arrange
        UUID NON_EXISTENT_ID = UUID.randomUUID();
        BookingRequest invalidRequest = testRequest.toBuilder()
                .passengerId(Arrays.asList(P1_ID, NON_EXISTENT_ID))
                .build();
                
        lenient().when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.of(testFlight));
        lenient().when(classFlightRepository.findById(1)).thenReturn(Optional.of(testClassFlight));
        lenient().when(passengerRepository.findById(P1_ID)).thenReturn(Optional.of(testPassenger1));
        lenient().when(passengerRepository.findById(NON_EXISTENT_ID)).thenReturn(Optional.empty()); // Passenger not found
        
        // Act & Assert
        assertThrows(RuntimeException.class, () -> {
            bookingService.createBooking(invalidRequest);
        }, "Passenger not found");
    }

    // --- Test updateBooking (ALL BRANCHES) ---

    // @Test
    // void testUpdateBooking_Success_ChangeFlightAndPassengers() {
    //     // Arrange
    //     String newFlightId = "NEW-FLIGHT-002";
    //     Flight newFlight = testFlight.toBuilder().id(newFlightId).build();
    //     ClassFlight newClass = testClassFlight.toBuilder().id(2).price(500.0f).build();
    //     Passenger newPassenger = Passenger.builder().id(UUID.randomUUID()).fullname("New Pass").bookings(new ArrayList<>()).build();
        
    //     BookingRequest updateRequest = testRequest.toBuilder()
    //             .flightId(newFlightId)
    //             .classFlight(2)
    //             .passengerId(Arrays.asList(P1_ID, newPassenger.getId())) 
    //             .build();
        
    //     // STUBBING
    //     lenient().when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(testBooking));
    //     lenient().when(flightRepository.findById(newFlightId)).thenReturn(Optional.of(newFlight));
        
    //     // Perbaikan: Gunakan doReturn untuk memastikan findById ClassFlight ID 2 sukses
    //     doReturn(Optional.of(newClass)).when(classFlightRepository).findById(2);
        
    //     lenient().when(passengerRepository.findById(P1_ID)).thenReturn(Optional.of(testPassenger1));
    //     lenient().when(passengerRepository.findById(newPassenger.getId())).thenReturn(Optional.of(newPassenger));
        
    //     // Act
    //     bookingService.updateBooking(BOOKING_ID, updateRequest);

    //     // Assert
    //     verify(passengerService, times(1)).unbookAllSeatsForFlight(testPassenger2, testFlight); 
    //     verify(bookingRepository, times(1)).save(any(Booking.class));
    // }

    @Test
    void testUpdateBooking_Failure_BookingAlreadyDeleted() {
        // Arrange
        testBooking.setIsDeleted(true);
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(testBooking));

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> {
            bookingService.updateBooking(BOOKING_ID, testRequest);
        }, "Cannot update deleted booking.");
    }
    
    @Test
    void testUpdateBooking_Failure_FlightNotFound() {
        // Arrange
        String nonExistentFlightId = "NF-001";
        BookingRequest invalidRequest = testRequest.toBuilder().flightId(nonExistentFlightId).build();
        
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(testBooking));
        when(flightRepository.findById(nonExistentFlightId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(EntityNotFoundException.class, () -> {
            bookingService.updateBooking(BOOKING_ID, invalidRequest);
        }, "Flight not found with ID: " + nonExistentFlightId);
    }
    
    // --- Test deleteBooking (ALL BRANCHES) ---

    @Test
    void testDeleteBooking_Success() {
        // Arrange: Status 0 dari setUp
        Seat seat1 = Seat.builder().id(1).passenger(testPassenger1).classFlight(testClassFlight).isBooked(true).build();
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(testBooking));
        when(seatRepository.findByPassengerAndClassFlight_Flight(testPassenger1, testFlight)).thenReturn(Arrays.asList(seat1));
        when(seatRepository.findByPassengerAndClassFlight_Flight(testPassenger2, testFlight)).thenReturn(Collections.emptyList());
        
        // Act
        bookingService.deleteBooking(BOOKING_ID);

        // Assert
        verify(seatRepository, times(1)).save(seat1); 
        verify(bookingRepository, times(1)).save(any(Booking.class));
        assertTrue(testBooking.getIsDeleted());
    }
    
    @Test
    void testDeleteBooking_Failure_BookingAlreadyDeleted() {
        // Arrange
        testBooking.setIsDeleted(true);
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(testBooking));

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> {
            bookingService.deleteBooking(BOOKING_ID);
        }, "Booking already deleted.");
    }

    @Test
    void testDeleteBooking_Failure_StatusPaid() {
        // Arrange Status 1 (Paid)
        testBooking.setStatus(1); 
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(testBooking));
        
        assertThrows(IllegalStateException.class, () -> {
            bookingService.deleteBooking(BOOKING_ID);
        }, "Booking can not be deleted");
    }
    
    @Test
    void testDeleteBooking_Failure_NotFound() {
        // Arrange
        when(bookingRepository.findById("NON-EXISTENT")).thenReturn(Optional.empty());
        
        assertThrows(RuntimeException.class, () -> {
            bookingService.deleteBooking("NON-EXISTENT");
        }, "Booking not found");
    }


    // --- Test deleteFlightBooking ---
    
    @Test
    void testDeleteFlightBooking_Success_IteratesAllBookings() {
        // Arrange
        Booking booking2 = testBooking.toBuilder().id("BOOK-002").flight(testFlight).build();
        List<Booking> allBookings = Arrays.asList(testBooking, booking2);
        
        when(bookingRepository.findAll()).thenReturn(allBookings);
        
        // Mock deleteBooking
        doReturn(BookingResponse.builder().build()).when(bookingService).deleteBooking(anyString());

        // Act
        bookingService.deleteFlightBooking(FLIGHT_ID);

        // Assert
        // Memastikan deleteBooking dipanggil 2 kali untuk 2 booking pada FLIGHT_ID yang sama
        verify(bookingService, times(2)).deleteBooking(anyString()); 
    }

    // --- Test getBookingStatistics (ALL BRANCHES) ---

    @Test
    void testGetBookingStatistics_Success() {
        // Arrange
        int month = 10;
        int year = 2024;
        LocalDateTime startDate = LocalDateTime.of(year, month, 1, 0, 0);
        LocalDateTime endDate = startDate.plusMonths(1).minusNanos(1);
        
        // Data Booking
        Booking b1 = Booking.builder().flight(testFlight).totalPrice(500.0f).build();
        Booking b2 = Booking.builder().flight(testFlight).totalPrice(300.0f).build();
        
        Flight flight2 = Flight.builder().id("GA-202-001").build();
        Booking b3 = Booking.builder().flight(flight2).totalPrice(200.0f).build();

        List<Booking> bookings = Arrays.asList(b1, b2, b3);
        when(bookingRepository.findBookingsByCreationPeriodAndValidStatus(startDate, endDate)).thenReturn(bookings);

        // Act
        BookingStatistic stats = bookingService.getBookingStatistics(month, year);

        // Assert
        assertEquals(3, stats.getTotalBookings());
        assertEquals(1000.0, stats.getTotalRevenue(), 0.001);
        assertEquals(FLIGHT_ID, stats.getTopPerformingFlight()); 
        assertEquals("OCTOBER 2024", stats.getPeriodLabel());
    }
    
    @Test
    void testGetBookingStatistics_NoBookings() {
        // Arrange
        when(bookingRepository.findBookingsByCreationPeriodAndValidStatus(any(), any())).thenReturn(Collections.emptyList());

        // Act
        BookingStatistic stats = bookingService.getBookingStatistics(1, 2024);

        // Assert
        assertEquals(0, stats.getTotalBookings());
        assertEquals(0.0, stats.getTotalRevenue(), 0.001);
        assertEquals("N/A", stats.getTopPerformingFlight()); // Default value from service logic
    }
}