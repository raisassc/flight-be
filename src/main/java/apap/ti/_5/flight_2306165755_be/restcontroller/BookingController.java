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
        baseResponse.setMessage("booking retrieved successfully");
        baseResponse.setTimestamp(new Date());
        return new ResponseEntity<>(baseResponse, HttpStatus.OK);

    }

    @GetMapping("/bookings/{id}")
    public ResponseEntity<BaseResponse<BookingResponse>> getBooking(@PathVariable ("id") String id){
        var baseResponse = new BaseResponse<BookingResponse>();
        BookingResponse booking= bookingService.getBookingById(id);
        if(booking==null){
            baseResponse.setStatus(HttpStatus.BAD_REQUEST.value());
            baseResponse.setMessage("Tidak ada penerbangan yang ditemukan");
            baseResponse.setTimestamp(new Date());
             return new ResponseEntity<>(baseResponse, HttpStatus.BAD_REQUEST);
        } else{
            baseResponse.setStatus(HttpStatus.OK.value());
            baseResponse.setData(booking);
            baseResponse.setMessage("booking retrieved successfully");
            baseResponse.setTimestamp(new Date());
             return new ResponseEntity<>(baseResponse, HttpStatus.OK);
        }
    }

    @PostMapping("/bookings/create")
    public ResponseEntity<BaseResponse<BookingResponse>> createAirplane(@Valid @RequestBody BookingRequest request, BindingResult bindingResult){
        var baseResponse = new BaseResponse<BookingResponse>();
        if (bindingResult.hasFieldErrors()) {
            StringBuilder errorMessages = new StringBuilder();
            List<FieldError> errors = bindingResult.getFieldErrors();
            for (FieldError error : errors) {
                errorMessages.append(error.getDefaultMessage()).append("; ");
            }

            baseResponse.setStatus(HttpStatus.BAD_REQUEST.value());
            baseResponse.setMessage(errorMessages.toString());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.BAD_REQUEST);
        }


        BookingResponse newBooking = bookingService.createBooking(request);

        if (newBooking== null) {
            baseResponse.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            baseResponse.setMessage("Booking gagal dibuat");
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.INTERNAL_SERVER_ERROR);
        }

        baseResponse.setStatus(HttpStatus.CREATED.value());
        baseResponse.setData(newBooking);
        baseResponse.setMessage("Data Booking berhasil dibuat");
        baseResponse.setTimestamp(new Date());
        return new ResponseEntity<>(baseResponse, HttpStatus.CREATED);
    }

    // 2. UPDATE BOOKING
    @PutMapping("/bookings/update/{id}") // Biasanya menggunakan PUT atau PATCH
    public ResponseEntity<BaseResponse<BookingResponse>> updateBooking(@PathVariable("id") String id, @Valid @RequestBody BookingRequest request, BindingResult bindingResult) {
        var baseResponse = new BaseResponse<BookingResponse>();
        
        if (bindingResult.hasFieldErrors()) {
             // ... (Error handling BindingResult tetap sama)
        }
        
        try {
            BookingResponse updatedBooking = bookingService.updateBooking(id, request);
            
            baseResponse.setStatus(HttpStatus.OK.value());
            baseResponse.setData(updatedBooking);
            baseResponse.setMessage("Booking berhasil diperbarui");
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.OK);
        } catch (RuntimeException e) {
            baseResponse.setStatus(HttpStatus.NOT_FOUND.value());
            baseResponse.setMessage(e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.NOT_FOUND); // 404
        }
    }
    
    // 3. DELETE BOOKING
    @DeleteMapping("/bookings/delete/{id}") // Menggunakan POST/PUT untuk soft delete
    public ResponseEntity<BaseResponse<String>> deleteBooking(@PathVariable("id") String id) {
        var baseResponse = new BaseResponse<String>();

        try {
            BookingResponse deletedBooking = bookingService.deleteBooking(id);
            
            baseResponse.setStatus(HttpStatus.OK.value());
            baseResponse.setMessage("Booking dengan kode " + deletedBooking.getBookingCode() + " berhasil dihapus (soft delete).");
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
