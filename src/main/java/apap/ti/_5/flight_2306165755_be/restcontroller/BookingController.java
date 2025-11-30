package apap.ti._5.flight_2306165755_be.restcontroller;

import java.util.Date;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import apap.ti._5.flight_2306165755_be.restdto.request.BookingRequest;
import apap.ti._5.flight_2306165755_be.restdto.response.BaseResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.BookingResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.BookingStatistic;
import apap.ti._5.flight_2306165755_be.restservice.BookingService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BookingController {
    private final BookingService bookingService;

    @PreAuthorize("hasAnyAuthority('CUSTOMER','SUPERADMIN','FLIGHT_AIRLINE')")
    @GetMapping("/bookings")
     public ResponseEntity<BaseResponse<List<BookingResponse>>> getAllBookings(
        @RequestParam(required = false) String flightNumber,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String searchQuery
    ){
        var baseResponse = new BaseResponse<List<BookingResponse>>();

        List<BookingResponse> bookings = bookingService.getFilteredBookings(
            flightNumber, 
            status, 
            searchQuery
        );
        
        baseResponse.setStatus(HttpStatus.OK.value());
        baseResponse.setData(bookings);
        baseResponse.setMessage("Bookings retrieved successfully");
        baseResponse.setTimestamp(new Date());
        return new ResponseEntity<>(baseResponse, HttpStatus.OK);

    }

    @PreAuthorize("hasAnyAuthority('CUSTOMER','SUPERADMIN')")
    @GetMapping("/bookings/{id}")
    public ResponseEntity<BaseResponse<BookingResponse>> getBooking(@PathVariable ("id") UUID id){
        var baseResponse = new BaseResponse<BookingResponse>();
        BookingResponse booking = bookingService.getBookingById(id);
        
        if (booking == null) {
            baseResponse.setStatus(HttpStatus.NOT_FOUND.value()); // Menggunakan 404
            baseResponse.setMessage("Booking with ID " + id + " not found."); // Pesan Bahasa Inggris
            baseResponse.setTimestamp(new Date());
             return new ResponseEntity<>(baseResponse, HttpStatus.NOT_FOUND);
        } else {
            baseResponse.setStatus(HttpStatus.OK.value());
            baseResponse.setData(booking);
            baseResponse.setMessage("Booking retrieved successfully");
            baseResponse.setTimestamp(new Date());
             return new ResponseEntity<>(baseResponse, HttpStatus.OK);
        }
    }

    @PreAuthorize("hasAnyAuthority('CUSTOMER','SUPERADMIN')")
    @PostMapping("/bookings/create")
    public ResponseEntity<BaseResponse<BookingResponse>> createAirplane(@Valid @RequestBody BookingRequest request, BindingResult bindingResult){
        var baseResponse = new BaseResponse<BookingResponse>();
        
        // 1. Validation Error (400 Bad Request)
        if (bindingResult.hasFieldErrors()) {
            StringBuilder errorMessages = new StringBuilder();
            List<FieldError> errors = bindingResult.getFieldErrors();
            for (FieldError error : errors) {
                errorMessages.append(error.getDefaultMessage()).append("; ");
            }

            baseResponse.setStatus(HttpStatus.BAD_REQUEST.value());
            baseResponse.setMessage("Validation failed: " + errorMessages.toString());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.BAD_REQUEST);
        }

        try {
            // Panggil Service Layer
            BookingResponse newBooking = bookingService.createBooking(request);

            // 2. Success (201 Created)
            baseResponse.setStatus(HttpStatus.CREATED.value());
            baseResponse.setData(newBooking);
            baseResponse.setMessage("Booking created successfully");
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.CREATED);
            
        } catch (EntityNotFoundException e) {
            // 3. Entity Not Found (404 Not Found - e.g., Flight/Class/Passenger ID not found)
            baseResponse.setStatus(HttpStatus.NOT_FOUND.value());
            baseResponse.setMessage(e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.NOT_FOUND);
            
        } catch (IllegalStateException e) {
            // 4. Business Logic Error (400 Bad Request - e.g., Passenger already booked on this flight)
            baseResponse.setStatus(HttpStatus.BAD_REQUEST.value());
            baseResponse.setMessage(e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.BAD_REQUEST);
            
        } catch (Exception e) {
            // 5. General/Unexpected Error (500 Internal Server Error)
            baseResponse.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            baseResponse.setMessage("An unexpected error occurred during booking creation: " + e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @PreAuthorize("hasAnyAuthority('CUSTOMER','SUPERADMIN')")
    @PutMapping("/bookings/{id}/update")
    public ResponseEntity<BaseResponse<BookingResponse>> updateBooking(@PathVariable("id") UUID id, @Valid @RequestBody BookingRequest request, BindingResult bindingResult) {
        var baseResponse = new BaseResponse<BookingResponse>();
        
        // 1. Validation Error (400 Bad Request)
        if (bindingResult.hasFieldErrors()) {
            StringBuilder errorMessages = new StringBuilder();
            List<FieldError> errors = bindingResult.getFieldErrors();
            for (FieldError error : errors) {
                errorMessages.append(error.getDefaultMessage()).append("; ");
            }

            baseResponse.setStatus(HttpStatus.BAD_REQUEST.value());
            baseResponse.setMessage("Validation failed: " + errorMessages.toString());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.BAD_REQUEST);
        }

        try {
            // Panggil Service Layer
            BookingResponse updatedBooking = bookingService.updateBooking(id, request);
            
            // 2. Success (200 OK)
            baseResponse.setStatus(HttpStatus.OK.value());
            baseResponse.setData(updatedBooking);
            baseResponse.setMessage("Booking successfully updated");
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.OK);
            
        } catch (EntityNotFoundException e) { // Menangkap EntityNotFoundException secara spesifik
            // 3. Entity Not Found (404 Not Found - Booking, Flight, Class, or Passenger ID not found)
            baseResponse.setStatus(HttpStatus.NOT_FOUND.value());
            baseResponse.setMessage(e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.NOT_FOUND); // 404
            
        } catch (IllegalStateException e) { // Menangkap IllegalStateException secara spesifik
            // 4. Business Logic Error (400 Bad Request - e.g., Cannot update cancelled booking, Passenger conflict)
            baseResponse.setStatus(HttpStatus.BAD_REQUEST.value());
            baseResponse.setMessage(e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.BAD_REQUEST); // 400
            
        } catch (Exception e) {
            // 5. General/Unexpected Error (500 Internal Server Error)
            baseResponse.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            baseResponse.setMessage("An unexpected error occurred during booking update: " + e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    
    @PreAuthorize("hasAnyAuthority('SUPERADMIN', 'FLIGHT_AIRLINE', 'CUSTOMER')")
    @PutMapping("/bookings/{id}/update-status")
    public ResponseEntity<BaseResponse<String>> updateBookingStatus(@PathVariable("id") UUID id) {
        var baseResponse = new BaseResponse<String>();
        
        try {
            bookingService.updateStatus(id);

            baseResponse.setStatus(HttpStatus.OK.value());
            baseResponse.setMessage("Booking status successfully updated to Paid.");
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.OK);

        } catch (IllegalStateException e) {
            baseResponse.setStatus(HttpStatus.BAD_REQUEST.value());
            baseResponse.setMessage("Status update failed: " + e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.BAD_REQUEST);

        } catch (Exception e) {
            baseResponse.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            baseResponse.setMessage("An unexpected error occurred during booking status update: " + e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @PreAuthorize("hasAnyAuthority('CUSTOMER','SUPERADMIN')")
    @DeleteMapping("/bookings/{id}/delete")
    public ResponseEntity<BaseResponse<String>> deleteBooking(@PathVariable("id") UUID id) {
        var baseResponse = new BaseResponse<String>();

        try {
            BookingResponse deletedBooking = bookingService.deleteBooking(id, false); 
            baseResponse.setStatus(HttpStatus.OK.value());
            baseResponse.setMessage("Booking with code " + deletedBooking.getBookingCode() + " successfully cancelled (soft deleted).");
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.OK);
            
        } catch (IllegalStateException e) {
            baseResponse.setStatus(HttpStatus.BAD_REQUEST.value());
            baseResponse.setMessage(e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.BAD_REQUEST); // 400
            
        } catch (RuntimeException e) {
            baseResponse.setStatus(HttpStatus.NOT_FOUND.value());
            baseResponse.setMessage(e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.NOT_FOUND); // 404
            
        } catch (Exception e) {
            baseResponse.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            baseResponse.setMessage("An unexpected error occurred during booking cancellation: " + e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/statistics")
    public ResponseEntity<BaseResponse<BookingStatistic>> getStatistics(
        @RequestParam(required = true) int month,
        @RequestParam(required = true) int year) 
    {
        var baseResponse = new BaseResponse<BookingStatistic>();
        
        BookingStatistic stats = bookingService.getBookingStatistics(month, year); 
        
        baseResponse.setStatus(HttpStatus.OK.value());
        baseResponse.setData(stats);
        baseResponse.setMessage("Statistics retrieved successfully");
        baseResponse.setTimestamp(new Date());
        
        return new ResponseEntity<>(baseResponse, HttpStatus.OK);
    }
}