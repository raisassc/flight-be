package apap.ti._5.flight_2306165755_be.restcontroller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import apap.ti._5.flight_2306165755_be.restdto.response.BaseResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.ClassFlightResponse;
import apap.ti._5.flight_2306165755_be.restservice.ClassFlightService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import java.util.Date; // Asumsi Date diimpor untuk timestamp

@RestController
@RequestMapping("/api/class-flight")
@RequiredArgsConstructor
public class ClassFlightController {

    private final ClassFlightService classFlightService;

    @DeleteMapping("/{classFlightId}")
    public ResponseEntity<BaseResponse<ClassFlightResponse>> deleteClassFlight(@PathVariable("classFlightId") Integer classFlightId) {
        
        // Buat BaseResponse untuk menampung hasil atau pesan error
        BaseResponse<ClassFlightResponse> baseResponse = new BaseResponse<>();
        
        try {
            // Asumsi service method mengembalikan ClassFlightResponse setelah sukses delete
            ClassFlightResponse result = classFlightService.deleteClassFlight(classFlightId);
            
            // Set sukses (HTTP 200 OK)
            baseResponse.setStatus(HttpStatus.OK.value());
            baseResponse.setData(result);
            baseResponse.setMessage("ClassFlight deleted successfully.");
            // baseResponse.setTimestamp(new Date()); // Jika properti ini ada
            
            return ResponseEntity.ok(baseResponse);

        } catch (EntityNotFoundException | IllegalStateException e) {
            // Tangkap semua business logic exceptions (termasuk IllegalStateException dari bookedSeats)
            // dan petakan ke HTTP 400 Bad Request.
            
            // Set error (HTTP 400 BAD REQUEST)
            baseResponse.setStatus(HttpStatus.BAD_REQUEST.value());
            baseResponse.setData(null);
            baseResponse.setMessage("Failed to delete ClassFlight: " + e.getMessage());
            // baseResponse.setTimestamp(new Date());

            // Kembalikan ResponseEntity dengan status 400 dan body BaseResponse
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(baseResponse);
            
        } catch (Exception e) {
            // Tangkap semua error tak terduga -> HTTP 500 Internal Server Error
            baseResponse.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            baseResponse.setData(null);
            baseResponse.setMessage("An unexpected error occurred: " + e.getMessage());

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(baseResponse);
        }
    }
}