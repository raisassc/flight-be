package apap.ti._5.flight_2306165755_be.restcontroller;

import apap.ti._5.flight_2306165755_be.restdto.request.BookingRequest;
import apap.ti._5.flight_2306165755_be.restdto.response.BaseResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.BookingResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.BookingStatistic;
import apap.ti._5.flight_2306165755_be.restservice.BookingService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class BookingControllerTest {

    @Mock
    private BookingService bookingService;

    @Mock
    private BindingResult bindingResult;

    @InjectMocks
    private BookingController bookingController;

    private BookingResponse validResponse;
    private BookingRequest validRequest;
    private final String BOOKING_ID = "GA-123-001";
    private final String FLIGHT_ID = "FLT-001";

    @BeforeEach
    void setUp() {
        validResponse = BookingResponse.builder().bookingCode(BOOKING_ID).statusBooking("Unpaid").build();
        validRequest = BookingRequest.builder()
                .flightId(FLIGHT_ID).classFlight(1).passengerId(Arrays.asList(UUID.randomUUID())).build();
    }
    
    // --- 1. GET /api/bookings ---

    @Test
    void testGetAllBookings_Success() {
        // Arrange
        List<BookingResponse> mockList = Arrays.asList(validResponse);
        when(bookingService.getAllBooking()).thenReturn(mockList);

        // Act
        ResponseEntity<BaseResponse<List<BookingResponse>>> responseEntity =
                bookingController.getAllBookings();

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals(1, responseEntity.getBody().getData().size());
        assertEquals("Bookings retrieved successfully", responseEntity.getBody().getMessage());
    }

    // --- 2. GET /api/bookings/{id} ---

    @Test
    void testGetBooking_Found() {
        // Arrange
        when(bookingService.getBookingById(BOOKING_ID)).thenReturn(validResponse);

        // Act
        ResponseEntity<BaseResponse<BookingResponse>> responseEntity =
                bookingController.getBooking(BOOKING_ID);

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals(BOOKING_ID, responseEntity.getBody().getData().getBookingCode());
    }

    @Test
    void testGetBooking_NotFound_Returns404() {
        // Arrange
        when(bookingService.getBookingById(anyString())).thenReturn(null);

        // Act
        ResponseEntity<BaseResponse<BookingResponse>> responseEntity =
                bookingController.getBooking("NON-EXISTENT");

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, responseEntity.getStatusCode());
        assertTrue(responseEntity.getBody().getMessage().contains("not found"));
    }

    // --- 3. POST /api/bookings/create ---

    @Test
    void testCreateBooking_Success_ReturnsCreated() {
        // Arrange
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(bookingService.createBooking(validRequest)).thenReturn(validResponse);

        // Act
        ResponseEntity<BaseResponse<BookingResponse>> responseEntity =
                bookingController.createAirplane(validRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.CREATED, responseEntity.getStatusCode());
        assertEquals("Booking created successfully", responseEntity.getBody().getMessage());
    }

    @Test
    void testCreateBooking_Failure_BindingResultError_Returns400() {
        // Arrange (Validation Error Branch)
        when(bindingResult.hasFieldErrors()).thenReturn(true);
        FieldError error = new FieldError("bookingRequest", "flightId", "Flight ID cannot be null.");
        when(bindingResult.getFieldErrors()).thenReturn(Arrays.asList(error));

        // Act
        ResponseEntity<BaseResponse<BookingResponse>> responseEntity =
                bookingController.createAirplane(validRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, responseEntity.getStatusCode());
        assertTrue(responseEntity.getBody().getMessage().startsWith("Validation failed:"));
    }
    
    @Test
    void testCreateBooking_Failure_EntityNotFound_Returns404() {
        // Arrange (EntityNotFoundException Branch)
        String errorMessage = "Flight not found with ID: " + FLIGHT_ID;
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(bookingService.createBooking(any(BookingRequest.class)))
                .thenThrow(new EntityNotFoundException(errorMessage));

        // Act
        ResponseEntity<BaseResponse<BookingResponse>> responseEntity =
                bookingController.createAirplane(validRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, responseEntity.getStatusCode());
        assertEquals(errorMessage, responseEntity.getBody().getMessage());
    }

    @Test
    void testCreateBooking_Failure_IllegalState_Returns400() {
        // Arrange (IllegalStateException Branch - Business Logic Conflict)
        String errorMessage = "Passenger already has an active booking on this flight.";
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(bookingService.createBooking(any(BookingRequest.class)))
                .thenThrow(new IllegalStateException(errorMessage));

        // Act
        ResponseEntity<BaseResponse<BookingResponse>> responseEntity =
                bookingController.createAirplane(validRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, responseEntity.getStatusCode());
        assertEquals(errorMessage, responseEntity.getBody().getMessage());
    }

    @Test
    void testCreateBooking_Failure_GeneralException_Returns500() {
        // Arrange (Exception Catch All Branch)
        String errorMessage = "Database connection lost.";
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(bookingService.createBooking(any(BookingRequest.class)))
                .thenThrow(new RuntimeException(errorMessage));

        // Act
        ResponseEntity<BaseResponse<BookingResponse>> responseEntity =
                bookingController.createAirplane(validRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, responseEntity.getStatusCode());
        assertTrue(responseEntity.getBody().getMessage().contains("An unexpected error occurred during booking creation: " + errorMessage));
    }

    // --- 4. PUT /api/bookings/update/{id} ---

    @Test
    void testUpdateBooking_Success_ReturnsOk() {
        // Arrange
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(bookingService.updateBooking(eq(BOOKING_ID), any(BookingRequest.class)))
                .thenReturn(validResponse.toBuilder().statusBooking("Paid").build());

        // Act
        ResponseEntity<BaseResponse<BookingResponse>> responseEntity =
                bookingController.updateBooking(BOOKING_ID, validRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals("Booking successfully updated", responseEntity.getBody().getMessage());
    }
    
    @Test
    void testUpdateBooking_Failure_BindingResultError_Returns400() {
        // Arrange (Validation Error Branch)
        when(bindingResult.hasFieldErrors()).thenReturn(true);
        FieldError error = new FieldError("bookingRequest", "contactEmail", "Email is required.");
        when(bindingResult.getFieldErrors()).thenReturn(Arrays.asList(error));

        // Act
        ResponseEntity<BaseResponse<BookingResponse>> responseEntity =
                bookingController.updateBooking(BOOKING_ID, validRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, responseEntity.getStatusCode());
        assertTrue(responseEntity.getBody().getMessage().contains("Validation failed:"));
    }


    @Test
    void testUpdateBooking_Failure_EntityNotFound_Returns404() {
        // Arrange (EntityNotFoundException Branch)
        String errorMessage = "Booking not found with ID: " + BOOKING_ID;
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(bookingService.updateBooking(eq(BOOKING_ID), any(BookingRequest.class)))
                .thenThrow(new EntityNotFoundException(errorMessage));

        // Act
        ResponseEntity<BaseResponse<BookingResponse>> responseEntity =
                bookingController.updateBooking(BOOKING_ID, validRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, responseEntity.getStatusCode()); 
        assertEquals(errorMessage, responseEntity.getBody().getMessage());
    }

    @Test
    void testUpdateBooking_Failure_IllegalState_Returns400() {
        // Arrange (IllegalStateException Branch - Business Logic Conflict)
        String errorMessage = "Cannot update a cancelled booking.";
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(bookingService.updateBooking(eq(BOOKING_ID), any(BookingRequest.class)))
                .thenThrow(new IllegalStateException(errorMessage));

        // Act
        ResponseEntity<BaseResponse<BookingResponse>> responseEntity =
                bookingController.updateBooking(BOOKING_ID, validRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, responseEntity.getStatusCode()); 
        assertEquals(errorMessage, responseEntity.getBody().getMessage());
    }

    @Test
    void testUpdateBooking_Failure_GeneralException_Returns500() {
        // Arrange (Exception Catch All Branch)
        String errorMessage = "Network timeout.";
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(bookingService.updateBooking(anyString(), any(BookingRequest.class)))
                .thenThrow(new RuntimeException(errorMessage));

        // Act
        ResponseEntity<BaseResponse<BookingResponse>> responseEntity =
                bookingController.updateBooking(BOOKING_ID, validRequest, bindingResult);

        // Assert
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, responseEntity.getStatusCode());
        assertTrue(responseEntity.getBody().getMessage().contains("An unexpected error occurred during booking update: " + errorMessage));
    }


    // --- 5. DELETE /api/bookings/delete/{id} ---

    @Test
    void testDeleteBooking_Success_ReturnsOk() {
        // Arrange
        when(bookingService.deleteBooking(eq(BOOKING_ID), eq(false))).thenReturn(validResponse);

        // Act
        ResponseEntity<BaseResponse<String>> responseEntity =
                bookingController.deleteBooking(BOOKING_ID);

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertTrue(responseEntity.getBody().getMessage().contains("successfully cancelled (soft deleted)."));
        verify(bookingService).deleteBooking(BOOKING_ID, false);
    }

    @Test
    void testDeleteBooking_Failure_IllegalState_Returns400() {
        // Arrange (IllegalStateException Branch - Business Logic Conflict)
        String errorMessage = "Cannot cancel booking. The associated flight is currently in progress (in flight).";
        when(bookingService.deleteBooking(anyString(), anyBoolean())).thenThrow(new IllegalStateException(errorMessage));

        // Act
        ResponseEntity<BaseResponse<String>> responseEntity =
                bookingController.deleteBooking(BOOKING_ID);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, responseEntity.getStatusCode());
        assertEquals(errorMessage, responseEntity.getBody().getMessage());
    }

    @Test
    void testDeleteBooking_Failure_NotFound_Returns404() {
        // Arrange (RuntimeException/Not Found Branch)
        String errorMessage = "Deletion failed: Booking with ID GA-123-001 not found.";
        when(bookingService.deleteBooking(anyString(), anyBoolean())).thenThrow(new RuntimeException(errorMessage));

        // Act
        ResponseEntity<BaseResponse<String>> responseEntity =
                bookingController.deleteBooking(BOOKING_ID);

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, responseEntity.getStatusCode()); 
        assertEquals(errorMessage, responseEntity.getBody().getMessage());
    }

//     @Test
//     void testDeleteBooking_Failure_GeneralException_Returns500() {
//         // Arrange (Exception Catch All Branch)
//         String errorMessage = "Service unavailable.";
//         when(bookingService.deleteBooking(anyString(), anyBoolean())).thenThrow(new RuntimeException(errorMessage));

//         // Act
//         ResponseEntity<BaseResponse<String>> responseEntity =
//                 bookingController.deleteBooking(BOOKING_ID);

//         // Assert
//         assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, responseEntity.getStatusCode());
//         assertTrue(responseEntity.getBody().getMessage().contains("An unexpected error occurred during booking cancellation: " + errorMessage));
//     }

    // --- 6. GET /api/statistics ---

    @Test
    void testGetStatistics_Success() {
        // Arrange
        BookingStatistic mockStats = new BookingStatistic(10, 1000.0, "GA-TOP", null, "JANUARY 2024");
        when(bookingService.getBookingStatistics(eq(1), eq(2024))).thenReturn(mockStats);

        // Act
        ResponseEntity<BaseResponse<BookingStatistic>> responseEntity =
                bookingController.getStatistics(1, 2024);

        // Assert
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals(10, responseEntity.getBody().getData().getTotalBookings());
        verify(bookingService).getBookingStatistics(1, 2024);
    }
}