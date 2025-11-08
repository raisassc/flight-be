package apap.ti._5.flight_2306165755_be.restcontroller;

import java.util.Date;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
    
    @GetMapping("/bookings")
    public ResponseEntity<BaseResponse<List<BookingResponse>>> getAllBookings(){
        var baseResponse = new BaseResponse<List<BookingResponse>>();
        List<BookingResponse> bookings = bookingService.getAllBooking();
        baseResponse.setStatus(HttpStatus.OK.value());
        baseResponse.setData(bookings);
        baseResponse.setMessage("Bookings retrieved successfully");
        baseResponse.setTimestamp(new Date());
        return new ResponseEntity<>(baseResponse, HttpStatus.OK);

    }

    @GetMapping("/bookings/{id}")
    public ResponseEntity<BaseResponse<BookingResponse>> getBooking(@PathVariable ("id") String id){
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

    // 2. UPDATE BOOKING
    @PutMapping("/bookings/update/{id}")
    public ResponseEntity<BaseResponse<BookingResponse>> updateBooking(@PathVariable("id") String id, @Valid @RequestBody BookingRequest request, BindingResult bindingResult) {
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
    
    // 3. DELETE BOOKING (Soft Delete)
    @DeleteMapping("/bookings/delete/{id}")
    public ResponseEntity<BaseResponse<String>> deleteBooking(@PathVariable("id") String id) {
        var baseResponse = new BaseResponse<String>();

        try {
            // Panggil Service Layer
            // isFlightDeleted = false karena kita menghapus booking secara independen
            BookingResponse deletedBooking = bookingService.deleteBooking(id, false); 
            
            // 1. Success (200 OK)
            baseResponse.setStatus(HttpStatus.OK.value());
            baseResponse.setMessage("Booking with code " + deletedBooking.getBookingCode() + " successfully cancelled (soft deleted).");
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.OK);
            
        } catch (IllegalStateException e) {
            // 2. Business Logic Error (400 Bad Request - e.g., Booking already deleted, Flight in progress/finished)
            baseResponse.setStatus(HttpStatus.BAD_REQUEST.value());
            baseResponse.setMessage(e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.BAD_REQUEST); // 400
            
        } catch (RuntimeException e) {
            // 3. Resource Not Found (404 Not Found - Booking ID not found. Catching RuntimeException for the orElseThrow in service layer)
            // Note: Idealnya, service layer menggunakan custom exception atau EntityNotFoundException.
            // Karena service menggunakan RuntimeException("Deletion failed... not found."), kita tangkap sebagai 404.
            baseResponse.setStatus(HttpStatus.NOT_FOUND.value());
            baseResponse.setMessage(e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.NOT_FOUND); // 404
            
        } catch (Exception e) {
            // 4. General/Unexpected Error (500 Internal Server Error)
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