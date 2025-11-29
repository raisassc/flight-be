package apap.ti._5.flight_2306165755_be.restcontroller;

import java.util.Date;
import java.util.List;
import java.util.NoSuchElementException;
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
import org.springframework.web.bind.annotation.RestController;

import apap.ti._5.flight_2306165755_be.restdto.request.PaymentMethod.CreatePaymentMethodReuqest;
import apap.ti._5.flight_2306165755_be.restdto.request.PaymentMethod.UpdatePaymentMethodRequest;
import apap.ti._5.flight_2306165755_be.restdto.response.BaseResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.PaymentMethodResponse;
import apap.ti._5.flight_2306165755_be.restservice.PaymentMethodService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/payment-methods")
@RequiredArgsConstructor
public class PaymentMethodController {
    
    private final PaymentMethodService paymentMethodService;

    @PreAuthorize("hasAnyAuthority('SUPERADMIN', 'CUSTOMER')")
    @GetMapping
    public ResponseEntity<BaseResponse<List<PaymentMethodResponse>>> getAllPaymentMethods() {
        var baseResponse = new BaseResponse<List<PaymentMethodResponse>>();
        
        List<PaymentMethodResponse> methods = paymentMethodService.getAllPaymentMethods();
        
        baseResponse.setStatus(HttpStatus.OK.value());
        baseResponse.setData(methods);
        baseResponse.setMessage("Payment methods retrieved successfully");
        baseResponse.setTimestamp(new Date());
        return new ResponseEntity<>(baseResponse, HttpStatus.OK);
    }

    @PreAuthorize("hasAuthority('SUPERADMIN')")
    @GetMapping("/{id}")
    public ResponseEntity<BaseResponse<PaymentMethodResponse>> getPaymentMethodById(@PathVariable("id") UUID id) {
        var baseResponse = new BaseResponse<PaymentMethodResponse>();
        
        try {
            PaymentMethodResponse method = paymentMethodService.getPaymentMethodById(id);
            
            baseResponse.setStatus(HttpStatus.OK.value());
            baseResponse.setData(method);
            baseResponse.setMessage("Payment method retrieved successfully");
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.OK);

        } catch (NoSuchElementException e) {
            baseResponse.setStatus(HttpStatus.NOT_FOUND.value());
            baseResponse.setMessage("Retrieval failed: " + e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.NOT_FOUND);

        } catch (Exception e) {
            baseResponse.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            baseResponse.setMessage("An unexpected error occurred during retrieval: " + e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @PreAuthorize("hasAuthority('SUPERADMIN')")
    @PostMapping("/create")
    public ResponseEntity<BaseResponse<PaymentMethodResponse>> createPaymentMethod(
            @Valid @RequestBody CreatePaymentMethodReuqest request, 
            BindingResult bindingResult) {
        
        var baseResponse = new BaseResponse<PaymentMethodResponse>();
        
        if (bindingResult.hasFieldErrors()) {
            StringBuilder errorMessages = new StringBuilder();
            for (FieldError error : bindingResult.getFieldErrors()) {
                errorMessages.append(error.getDefaultMessage()).append("; ");
            }
            baseResponse.setStatus(HttpStatus.BAD_REQUEST.value());
            baseResponse.setMessage("Validation failed: " + errorMessages.toString());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.BAD_REQUEST);
        }

        try {
            PaymentMethodResponse newMethod = paymentMethodService.createPaymentMethod(request);

            baseResponse.setStatus(HttpStatus.CREATED.value());
            baseResponse.setData(newMethod);
            baseResponse.setMessage("Payment method created successfully");
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.CREATED);
            
        } catch (Exception e) {
            baseResponse.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            baseResponse.setMessage("An unexpected error occurred during payment method creation: " + e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @PreAuthorize("hasAuthority('SUPERADMIN')")
    @PutMapping("/update-status/{id}")
    public ResponseEntity<BaseResponse<PaymentMethodResponse>> updateStatus(
            @PathVariable("id") UUID id, 
            @Valid @RequestBody UpdatePaymentMethodRequest request, 
            BindingResult bindingResult) {
        
        var baseResponse = new BaseResponse<PaymentMethodResponse>();

        if (bindingResult.hasFieldErrors()) {
            StringBuilder errorMessages = new StringBuilder();
            for (FieldError error : bindingResult.getFieldErrors()) {
                errorMessages.append(error.getDefaultMessage()).append("; ");
            }
            baseResponse.setStatus(HttpStatus.BAD_REQUEST.value());
            baseResponse.setMessage("Validation failed: " + errorMessages.toString());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.BAD_REQUEST);
        }
        
        try {
            PaymentMethodResponse updatedMethod = paymentMethodService.updatePaymentMethodStatus(id, request);
            
            baseResponse.setStatus(HttpStatus.OK.value());
            baseResponse.setData(updatedMethod);
            baseResponse.setMessage("Payment method status successfully updated");
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.OK);
            
        } catch (NoSuchElementException e) {
            baseResponse.setStatus(HttpStatus.NOT_FOUND.value());
            baseResponse.setMessage("Update failed: " + e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.NOT_FOUND);
            
        } catch (Exception e) {
            baseResponse.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            baseResponse.setMessage("An unexpected error occurred during status update: " + e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    
    @PreAuthorize("hasAuthority('SUPERADMIN')")
    @DeleteMapping("/delete/{id}")
    public ResponseEntity<BaseResponse<String>> softDeletePaymentMethod(@PathVariable("id") UUID id) {
        var baseResponse = new BaseResponse<String>();

        try {
            paymentMethodService.softDeletePaymentMethod(id);
            
            baseResponse.setStatus(HttpStatus.OK.value());
            baseResponse.setMessage("Payment method successfully soft-deleted.");
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.OK);
            
        } catch (NoSuchElementException e) {
            baseResponse.setStatus(HttpStatus.NOT_FOUND.value());
            baseResponse.setMessage("Deletion failed: " + e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.NOT_FOUND);
            
        } catch (Exception e) {
            baseResponse.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            baseResponse.setMessage("An unexpected error occurred during soft-delete: " + e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}