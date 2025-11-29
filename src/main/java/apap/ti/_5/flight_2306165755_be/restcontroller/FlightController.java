package apap.ti._5.flight_2306165755_be.restcontroller;

import java.util.Date;
import java.util.List;
import java.util.Map;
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

import apap.ti._5.flight_2306165755_be.restdto.request.AirplaneRequest;
import apap.ti._5.flight_2306165755_be.restdto.request.FlightAddRequest;
import apap.ti._5.flight_2306165755_be.restdto.response.AirplaneResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.BaseResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.FlightReminderResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.FlightResponse;
import apap.ti._5.flight_2306165755_be.restservice.FlightReminderService;
import apap.ti._5.flight_2306165755_be.restservice.FlightService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.websocket.server.PathParam;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class FlightController {

    private final FlightService flightService;
    private final FlightReminderService flightReminderService;

    @PreAuthorize("hasAnyAuthority('CUSTOMER', 'SUPERADMIN', 'FLIGHT_AIRLINE')")
    @GetMapping("/flights/all")
    public ResponseEntity<BaseResponse<List<FlightResponse>>> getAllFlights(
        @RequestParam(required = false) String airline,
        @RequestParam(required = false) String origin,
        @RequestParam(required = false) String destination,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) Boolean isDeleted,
        @RequestParam(required = false) String search
    ){
        var baseResponse = new BaseResponse<List<FlightResponse>>();
        List<FlightResponse> flights = flightService.getAllFlights(airline, origin, destination, status, isDeleted, search);
        baseResponse.setStatus(HttpStatus.OK.value());
        baseResponse.setData(flights);
        baseResponse.setMessage("flight retrieved successfully");
        baseResponse.setTimestamp(new Date());
        return new ResponseEntity<>(baseResponse, HttpStatus.OK);

    }

    @PreAuthorize("hasAnyAuthority('CUSTOMER', 'SUPERADMIN', 'FLIGHT_AIRLINE')")
    @GetMapping("/flights/{id}")
    public ResponseEntity<BaseResponse<FlightResponse>> getFlight(@PathVariable ("id") String id){
        var baseResponse = new BaseResponse<FlightResponse>();
        FlightResponse flight = flightService.getFlight(id);
        if(flight==null){
            baseResponse.setStatus(HttpStatus.BAD_REQUEST.value());
            baseResponse.setMessage("Tidak ada penerbangan yang ditemukan");
            baseResponse.setTimestamp(new Date());
             return new ResponseEntity<>(baseResponse, HttpStatus.BAD_REQUEST);
        } else{
            baseResponse.setStatus(HttpStatus.OK.value());
            baseResponse.setData(flight);
            baseResponse.setMessage("flight retrieved successfully");
            baseResponse.setTimestamp(new Date());
             return new ResponseEntity<>(baseResponse, HttpStatus.OK);
        }
    }

    @PreAuthorize("hasAnyAuthority('SUPERADMIN', 'FLIGHT_AIRLINE')")
    @PostMapping("/flights/create")
    public ResponseEntity<BaseResponse<FlightResponse>> createAirplane(@Valid @RequestBody FlightAddRequest request, BindingResult bindingResult){
        var baseResponse = new BaseResponse<FlightResponse>();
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


        FlightResponse newFlight = flightService.createFlights(request);

        if (newFlight== null) {
            baseResponse.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            baseResponse.setMessage("Flight gagal dibuat");
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.INTERNAL_SERVER_ERROR);
        }

        baseResponse.setStatus(HttpStatus.CREATED.value());
        baseResponse.setData(newFlight);
        baseResponse.setMessage("Data Flight berhasil dibuat");
        baseResponse.setTimestamp(new Date());
        return new ResponseEntity<>(baseResponse, HttpStatus.CREATED);
    }

    @PreAuthorize("hasAnyAuthority('SUPERADMIN', 'FLIGHT_AIRLINE')")
    @PutMapping("/flights/{id}/update")
    public ResponseEntity<BaseResponse<FlightResponse>> updateFlightMetadata(
        @PathVariable("id") String id, 
        @Valid @RequestBody FlightAddRequest request, 
        BindingResult bindingResult) 
    {
        var baseResponse = new BaseResponse<FlightResponse>();

        // 1. Handle Validation Errors
        if (bindingResult.hasFieldErrors()) {
            StringBuilder errorMessages = new StringBuilder();
            bindingResult.getFieldErrors().forEach(error -> errorMessages.append(error.getDefaultMessage()).append("; "));

            baseResponse.setStatus(HttpStatus.BAD_REQUEST.value());
            baseResponse.setMessage(errorMessages.toString());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.BAD_REQUEST);
        }
        
        try {
            FlightResponse updatedFlight = flightService.updateFlight(id, request);

            baseResponse.setStatus(HttpStatus.OK.value());
            baseResponse.setData(updatedFlight);
            baseResponse.setMessage("Flight metadata updated successfully");
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.OK);
            
        } catch (IllegalStateException e) {
            baseResponse.setStatus(HttpStatus.BAD_REQUEST.value());
            baseResponse.setMessage(e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.BAD_REQUEST);
        } catch (EntityNotFoundException e) {
            baseResponse.setStatus(HttpStatus.NOT_FOUND.value());
            baseResponse.setMessage(e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.NOT_FOUND);
        }
    }

    @PreAuthorize("hasAnyAuthority('SUPERADMIN', 'FLIGHT_AIRLINE')")
    @DeleteMapping("/flights/{id}/delete")
    public ResponseEntity<BaseResponse<FlightResponse>> deactiveFlights(@PathVariable ("id") String id){
        var baseResponse = new BaseResponse<FlightResponse>();

        try {
            FlightResponse cancelledFlight = flightService.cancelFlight(id); // Ini melempar Exception
            
            baseResponse.setStatus(HttpStatus.OK.value());
            baseResponse.setData(cancelledFlight);
            baseResponse.setMessage("Flight successfully cancelled/deactivated.");
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.OK);
            
        } catch (IllegalStateException e) {
            baseResponse.setStatus(HttpStatus.BAD_REQUEST.value()); 
            baseResponse.setMessage(e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.BAD_REQUEST);
        } catch (EntityNotFoundException e) {
            baseResponse.setStatus(HttpStatus.NOT_FOUND.value());
            baseResponse.setMessage(e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/flights/reminder")
    public ResponseEntity<?> getFlightReminder(
            @RequestParam(value = "interval", required = false) Integer interval,
            @RequestParam(value = "customerId", required = false) UUID customerId) {

        List<FlightReminderResponse> reminders = flightReminderService.getFlightReminders(interval, customerId);

        if (reminders.isEmpty()) {
            return ResponseEntity.ok(Map.of("message", "No upcoming flights found.", "data", reminders));
        }
        return ResponseEntity.ok(reminders);
    }

}
