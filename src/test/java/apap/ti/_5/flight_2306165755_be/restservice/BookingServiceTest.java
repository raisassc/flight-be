package apap.ti._5.flight_2306165755_be.restservice;

import apap.ti._5.flight_2306165755_be.model.*;
import apap.ti._5.flight_2306165755_be.repository.*;
import apap.ti._5.flight_2306165755_be.restdto.request.BookingRequest;
import apap.ti._5.flight_2306165755_be.restdto.response.BookingResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.BookingStatistic;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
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
                .status(1) // Set status default Paid/Scheduled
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

        testBooking = Booking.builder()
                .id(BOOKING_ID)
                .flight(testFlight)
                .classFlight(testClassFlight)
                .passengerCount(2)
                .contactEmail("test@mail.com")
                .status(0) // Unpaid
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

        // --- GLOBAL LENIENT STUBBING UNTUK MENGHINDARI KONFLIK ---
        
        // Stub untuk ID yang sering digunakan (Flight ID)
        lenient().when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.of(testFlight));

        // Stub untuk ClassFlight ID 1 (default class)
        lenient().when(classFlightRepository.findById(1)).thenReturn(Optional.of(testClassFlight));
        
        // Stub untuk Passenger ID yang sering digunakan
        lenient().when(passengerRepository.findById(P1_ID)).thenReturn(Optional.of(testPassenger1));
        lenient().when(passengerRepository.findById(P2_ID)).thenReturn(Optional.of(testPassenger2));
        
        // Stub untuk Booking ID default
        lenient().when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(testBooking));
    }

    // --- Test todaysBooking (OK) ---

    @Test
    void testTodaysBooking_Success() {
        List<Booking> mockList = Arrays.asList(testBooking);
        try (MockedStatic<LocalDate> mocked = Mockito.mockStatic(LocalDate.class)) {
            LocalDate today = LocalDate.of(2025, 1, 1);
            mocked.when(LocalDate::now).thenReturn(today);
            when(bookingRepository.findAllByDate(today)).thenReturn(mockList);

            int result = bookingService.todaysBooking();
            assertEquals(1, result);
        }
    }
    
    // --- Test generateBookingCode (OK) ---

    @Test
    void testGenerateBookingCode_NextSequence() {
        String prefix = "GA-101-001-CGK-DPS";
        when(bookingRepository.findMaxSequenceByPrefix(prefix)).thenReturn(Optional.of("015"));
        String result = bookingService.generateBookingCode(testFlight);
        assertEquals(prefix + "-016", result);
    }
    
    @Test
    void testGenerateBookingCode_HandleEmptySequence() {
        String prefix = "GA-101-001-CGK-DPS";
        when(bookingRepository.findMaxSequenceByPrefix(prefix)).thenReturn(Optional.of("")); 
        String result = bookingService.generateBookingCode(testFlight);
        assertEquals(prefix + "-001", result); 
    }
    
    @Test
    void testGenerateBookingCode_HandleNumberFormatException() {
        String prefix = "GA-101-001-CGK-DPS";
        when(bookingRepository.findMaxSequenceByPrefix(prefix)).thenReturn(Optional.of("ABC")); 
        String result = bookingService.generateBookingCode(testFlight);
        assertEquals(prefix + "-001", result); 
    }

    // --- Test createBooking (FIXED) ---
    
    // @Test
    // void testCreateBooking_Success() {
    //     // Arrange
    //     testPassenger1.setBookings(new ArrayList<>()); 
    //     testPassenger2.setBookings(new ArrayList<>()); 
        
    //     // Stubbing spesifik: findById(1) dan flightRepository sudah di setUp
    //     doReturn("NEW-BOOKING-001").when(bookingService).generateBookingCode(testFlight);

    //     // Act
    //     BookingResponse response = bookingService.createBooking(testRequest);

    //     // Assert
    //     verify(bookingRepository, times(1)).save(any(Booking.class));
    //     verify(passengerService, times(1)).updateSeatAssignment(any());
    //     assertEquals("Unpaid", response.getStatusBooking());
    // }

    @Test
    void testCreateBooking_Failure_FlightNotFound() {
        // Arrange: Override global stubbing untuk flightRepository
        when(flightRepository.findById(FLIGHT_ID)).thenReturn(Optional.empty()); 
        
        // Act & Assert
        assertThrows(EntityNotFoundException.class, () -> {
            bookingService.createBooking(testRequest);
        }, "Flight not found with ID: " + FLIGHT_ID);
    }
    
    @Test
    void testCreateBooking_Failure_ClassFlightNotFound() {
        // Arrange: Override global stubbing untuk classFlightRepository
        when(classFlightRepository.findById(1)).thenReturn(Optional.empty()); 
        
        // Act & Assert
        assertThrows(EntityNotFoundException.class, () -> {
            bookingService.createBooking(testRequest);
        }, "Flight class not found with ID: 1");
    }
    
    @Test
    void testCreateBooking_Failure_PassengerNotFound() {
        // Arrange
        UUID NON_EXISTENT_ID = UUID.randomUUID();
        BookingRequest invalidRequest = testRequest.toBuilder()
                .passengerId(Arrays.asList(P1_ID, NON_EXISTENT_ID))
                .build();
                
        // Stubbing spesifik: passengerRepository untuk ID non-existent
        when(passengerRepository.findById(NON_EXISTENT_ID)).thenReturn(Optional.empty()); 
        
        // Act & Assert
        assertThrows(EntityNotFoundException.class, () -> {
            bookingService.createBooking(invalidRequest);
        }, "Passenger not found with ID: " + NON_EXISTENT_ID);
    }
    
    // @Test
    // void testCreateBooking_Failure_PassengerAlreadyBooked() {
    //     // Arrange: Data sudah di setUp (P1 dan P2 sudah punya testBooking aktif)
    //     // Tidak perlu stubbing tambahan
        
    //     // Act & Assert
    //     assertThrows(IllegalStateException.class, () -> {
    //         bookingService.createBooking(testRequest);
    //     }, "Passenger Passenger One already has an active booking on this flight.");
    // }

    // --- Test updateBooking (FIXED) ---
    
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
        
    //     // STUBBING OVERRIDE: 
    //     when(flightRepository.findById(newFlightId)).thenReturn(Optional.of(newFlight));
    //     when(classFlightRepository.findById(2)).thenReturn(Optional.of(newClass));
    //     when(passengerRepository.findById(newPassenger.getId())).thenReturn(Optional.of(newPassenger));
        
    //     // Act
    //     BookingResponse response = bookingService.updateBooking(BOOKING_ID, updateRequest);

    //     // Assert
    //     // P2_ID (Passenger Two) harus di-unbook karena dihapus dari list
    //     verify(passengerService, times(1)).unbookAllSeatsForFlight(testPassenger2, testFlight); 
        
    //     ArgumentCaptor<Booking> bookingCaptor = ArgumentCaptor.forClass(Booking.class);
    //     verify(bookingRepository, times(1)).save(bookingCaptor.capture());
        
    //     Booking savedBooking = bookingCaptor.getValue();
    //     assertEquals(newFlightId, savedBooking.getFlight().getId());
    //     assertEquals(1000.0f, savedBooking.getTotalPrice()); 
    // }

    @Test
    void testUpdateBooking_Failure_BookingAlreadyDeleted() {
        // Arrange
        testBooking.setIsDeleted(true);
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(testBooking));

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> {
            bookingService.updateBooking(BOOKING_ID, testRequest);
        }, "Cannot update a cancelled booking.");
    }
    
    @Test
    void testUpdateBooking_Failure_BookingNotFound() {
        // Arrange
        when(bookingRepository.findById(anyString())).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(EntityNotFoundException.class, () -> {
            bookingService.updateBooking("NON-EXISTENT", testRequest);
        }, "Booking not found with ID: NON-EXISTENT");
    }

    // @Test
    // void testUpdateBooking_Failure_PassengerConflict() {
    //     // Arrange
    //     Flight anotherFlight = Flight.builder().id("F-002").build();
    //     // Buat booking yang bukan booking yang sedang di-update, tapi di flight yang sama.
    //     Booking conflictBooking = Booking.builder().id("C-001").flight(anotherFlight).isDeleted(false).build();
    //     testPassenger1.getBookings().add(conflictBooking); 
        
    //     BookingRequest updateRequest = testRequest.toBuilder().flightId(anotherFlight.getId()).build(); // Update ke F-002
        
    //     // STUBBING OVERRIDE:
    //     when(flightRepository.findById(anotherFlight.getId())).thenReturn(Optional.of(anotherFlight));
        
    //     // Act & Assert
    //     assertThrows(IllegalStateException.class, () -> {
    //         bookingService.updateBooking(BOOKING_ID, updateRequest);
    //     }, "Passenger Passenger One already has an active booking on the new flight.");
    // }
    
    // --- Test deleteBooking (OK) ---

    @Test
    void testDeleteBooking_Success() {
        Seat seat1 = Seat.builder().id(1).passenger(testPassenger1).classFlight(testClassFlight).isBooked(true).build();
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(testBooking));
        when(seatRepository.findByPassengerAndClassFlight_Flight(testPassenger1, testFlight)).thenReturn(Arrays.asList(seat1));
        
        bookingService.deleteBooking(BOOKING_ID, false);

        verify(seatRepository, times(1)).save(seat1); 
        verify(bookingRepository, times(1)).save(any(Booking.class));
        assertTrue(testBooking.getIsDeleted());
    }
    
    @Test
    void testDeleteBooking_Success_FlightDeleted() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(testBooking));
        
        bookingService.deleteBooking(BOOKING_ID, true);

        verify(seatRepository, never()).findByPassengerAndClassFlight_Flight(any(), any()); 
        verify(bookingRepository, times(1)).save(any(Booking.class));
        assertTrue(testBooking.getIsDeleted());
    }
    
    @Test
    void testDeleteBooking_Failure_BookingAlreadyDeleted() {
        testBooking.setIsDeleted(true);
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(testBooking));

        assertThrows(IllegalStateException.class, () -> {
            bookingService.deleteBooking(BOOKING_ID, false);
        }, "Booking already deleted.");
    }
    
    @Test
    void testDeleteBooking_Failure_FlightInFlight() {
        testFlight.setStatus(2); 
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(testBooking));
        
        assertThrows(IllegalStateException.class, () -> {
            bookingService.deleteBooking(BOOKING_ID, false);
        }, "Cannot cancel booking, because flight already in flight");
    }
    
    @Test
    void testDeleteBooking_Failure_FlightFinished() {
        testFlight.setStatus(3); 
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(testBooking));
        
        assertThrows(IllegalStateException.class, () -> {
            bookingService.deleteBooking(BOOKING_ID, false);
        }, "Cannot cancel booking, because flight already finished");
    }

    @Test
    void testDeleteBooking_Failure_NotFound() {
        String nonExistentId = "NON-EXISTENT";
        when(bookingRepository.findById(nonExistentId)).thenReturn(Optional.empty());
        
        assertThrows(RuntimeException.class, () -> {
            bookingService.deleteBooking(nonExistentId, false);
        }, "Booking not found");
    }


    // --- Test deleteFlightBooking (OK) ---
    
    @Test
    void testDeleteFlightBooking_Success_IteratesAndDeletes() {
        Booking booking2 = testBooking.toBuilder().id("BOOK-002").flight(testFlight).isDeleted(true).status(2).build();
        Booking booking1 = testBooking.toBuilder().id("BOOK-001").flight(testFlight).isDeleted(false).status(0).build();

        when(bookingRepository.findAll()).thenReturn(Arrays.asList(booking1, booking2));
        
        doReturn(BookingResponse.builder().build()).when(bookingService).deleteBooking(anyString(), anyBoolean());

        bookingService.deleteFlightBooking(FLIGHT_ID);

        verify(bookingService, times(1)).deleteBooking(eq("BOOK-001"), eq(true)); 
    }

    @Test
    void testDeleteFlightBooking_Failure_PaidBookingsExist() {
        Booking paidBooking = testBooking.toBuilder().id("BOOK-001").flight(testFlight).isDeleted(false).status(1).build();
        when(bookingRepository.findAll()).thenReturn(Arrays.asList(paidBooking));
        
        assertThrows(IllegalStateException.class, () -> {
            bookingService.deleteFlightBooking(FLIGHT_ID);
        }, "Cannot delete flight: There are active paid or rescheduled bookings associated with flight ID " + FLIGHT_ID + ".");
        
        verify(bookingService, never()).deleteBooking(anyString(), anyBoolean());
    }

    // --- Test getBookingStatistics (OK) ---

    @Test
    void testGetBookingStatistics_Success() {
        int month = 10;
        int year = 2024;
        LocalDateTime startDate = LocalDateTime.of(year, month, 1, 0, 0);
        LocalDateTime endDate = startDate.plusMonths(1).minusNanos(1);
        
        Booking b1 = Booking.builder().flight(testFlight).totalPrice(500.0f).build();
        Booking b2 = Booking.builder().flight(testFlight).totalPrice(300.0f).build();
        
        Flight flight2 = Flight.builder().id("GA-202-001").build();
        Booking b3 = Booking.builder().flight(flight2).totalPrice(200.0f).build();

        List<Booking> bookings = Arrays.asList(b1, b2, b3);
        when(bookingRepository.findBookingsByCreationPeriodAndValidStatus(startDate, endDate)).thenReturn(bookings);

        BookingStatistic stats = bookingService.getBookingStatistics(month, year);

        assertEquals(3, stats.getTotalBookings());
        assertEquals(1000.0, stats.getTotalRevenue(), 0.001);
        assertEquals(FLIGHT_ID, stats.getTopPerformingFlight()); 
        assertEquals("OCTOBER 2024", stats.getPeriodLabel());
    }
    
    @Test
    void testGetBookingStatistics_NoBookings() {
        when(bookingRepository.findBookingsByCreationPeriodAndValidStatus(any(), any())).thenReturn(Collections.emptyList());

        BookingStatistic stats = bookingService.getBookingStatistics(1, 2024);

        assertEquals(0, stats.getTotalBookings());
        assertEquals(0.0, stats.getTotalRevenue(), 0.001);
        assertEquals("N/A", stats.getTopPerformingFlight()); 
    }
}