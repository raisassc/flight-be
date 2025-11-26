package apap.ti._5.flight_2306165755_be.restcontroller;

import java.util.Date;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import org.springframework.boot.autoconfigure.graphql.GraphQlProperties.Http;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;

import apap.ti._5.flight_2306165755_be.restdto.request.AirplaneRequest;
import apap.ti._5.flight_2306165755_be.restdto.response.AirplaneResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.BaseResponse;
import apap.ti._5.flight_2306165755_be.restservice.AirplaneService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AirplaneController {
    private final AirplaneService airplaneService;

    @PreAuthorize("hasAnyAuthority('SUPERADMIN', 'FLIGHT_AIRLINE')")
    @GetMapping("/airplanes/all")
    public ResponseEntity<BaseResponse<List<AirplaneResponse>>> getAllAirplane(
        @RequestParam(value = "keyword", required = false) String keyword,
        @RequestParam(value = "year", required = false) Integer year,
        @RequestParam(value = "airlineId", required = false) String airlineId,
        @RequestParam(value = "status", required = false) String status){

        var baseResponse = new BaseResponse<List<AirplaneResponse>>();
        baseResponse.setStatus(HttpStatus.OK.value());
        baseResponse.setMessage("Get All Airplane Successfully");
        baseResponse.setData(airplaneService.getAllAirplane(keyword, year, airlineId, status));
        baseResponse.setTimestamp(new Date());
        return new ResponseEntity<>(baseResponse, HttpStatus.OK);
    }

    @PreAuthorize("hasAnyAuthority('SUPERADMIN', 'FLIGHT_AIRLINE')")
    @PostMapping("/airplanes/create")
    public ResponseEntity<BaseResponse<AirplaneResponse>> createAirplane(@Valid @RequestBody AirplaneRequest request, BindingResult bindingResult){
        var baseResponse = new BaseResponse<AirplaneResponse>();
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


        AirplaneResponse newAirplane = airplaneService.createAirplane(request);

        if (newAirplane == null) {
            baseResponse.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            baseResponse.setMessage("Post Gagal Dibuat");
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.INTERNAL_SERVER_ERROR);
        }

        baseResponse.setStatus(HttpStatus.CREATED.value());
        baseResponse.setData(newAirplane);
        baseResponse.setMessage("Data Post Berhasil Dibuat");
        baseResponse.setTimestamp(new Date());
        return new ResponseEntity<>(baseResponse, HttpStatus.CREATED);
    }

    @PreAuthorize("hasAnyAuthority('SUPERADMIN', 'FLIGHT_AIRLINE')")
    @DeleteMapping("/airplanes/{id}/delete")
    public ResponseEntity<BaseResponse<AirplaneResponse>> deactivateAirplane(
    @PathVariable String id){

        var baseResponse = new BaseResponse<AirplaneResponse>();
        AirplaneResponse deactivatedAirplane;

        try {
            deactivatedAirplane = airplaneService.deactivateAirplane(id);
            baseResponse.setStatus(HttpStatus.OK.value());
            baseResponse.setMessage("Airplane status successfully updated.");
            baseResponse.setData(deactivatedAirplane);

            return new ResponseEntity<>(baseResponse, HttpStatus.OK);

        } catch (NoSuchElementException e) {
            baseResponse.setStatus(HttpStatus.NOT_FOUND.value());
            baseResponse.setMessage(e.getMessage()); 
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.NOT_FOUND); 
            
        } catch (IllegalStateException e) {
            baseResponse.setStatus(HttpStatus.BAD_REQUEST.value()); 
            baseResponse.setMessage(e.getMessage()); 
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.BAD_REQUEST); 
            
        } catch (Exception e) {
            baseResponse.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            baseResponse.setMessage("An unexpected error occurred: " + e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.INTERNAL_SERVER_ERROR); // 500
        }
    }
}
