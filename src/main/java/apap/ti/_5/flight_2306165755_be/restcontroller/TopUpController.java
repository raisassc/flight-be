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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import apap.ti._5.flight_2306165755_be.restdto.request.topup.CreateTopUp;
import apap.ti._5.flight_2306165755_be.restdto.request.topup.UpdateTopUp;
import apap.ti._5.flight_2306165755_be.restdto.response.BaseResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.TopUpResponse;
import apap.ti._5.flight_2306165755_be.restservice.TopUpService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/top-up")
@RequiredArgsConstructor
public class TopUpController {
    
    private final TopUpService topUpService;

    @PreAuthorize("hasAuthority('CUSTOMER')")
    @PostMapping("/create")
    public ResponseEntity<BaseResponse<TopUpResponse>> createTopUp(
            @Valid @RequestBody CreateTopUp request, 
            BindingResult bindingResult) {
        
        var baseResponse = new BaseResponse<TopUpResponse>();
        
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
            TopUpResponse newTransaction = topUpService.createTopUp(request);

            baseResponse.setStatus(HttpStatus.CREATED.value());
            baseResponse.setData(newTransaction);
            baseResponse.setMessage("Top-Up transaction created successfully");
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.CREATED);
            
        } catch (NoSuchElementException e) {
            baseResponse.setStatus(HttpStatus.NOT_FOUND.value());
            baseResponse.setMessage("Creation failed: " + e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.NOT_FOUND);
            
        } catch (IllegalArgumentException e) {
            baseResponse.setStatus(HttpStatus.BAD_REQUEST.value());
            baseResponse.setMessage("Creation failed: " + e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.BAD_REQUEST);
            
        } catch (Exception e) {
            baseResponse.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            baseResponse.setMessage("An unexpected error occurred during top-up creation: " + e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @PreAuthorize("hasAuthority('SUPERADMIN')")
    @PutMapping("/update-status/{id}")
    public ResponseEntity<BaseResponse<TopUpResponse>> updateStatus(
            @PathVariable("id") UUID id, 
            @Valid @RequestBody UpdateTopUp request, 
            BindingResult bindingResult) {
        
        var baseResponse = new BaseResponse<TopUpResponse>();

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
            TopUpResponse updatedTransaction = topUpService.updateStatus(id, request);
            
            baseResponse.setStatus(HttpStatus.OK.value());
            baseResponse.setData(updatedTransaction);
            baseResponse.setMessage("Top-Up status successfully updated");
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.OK);
            
        } catch (NoSuchElementException e) {
            baseResponse.setStatus(HttpStatus.NOT_FOUND.value());
            baseResponse.setMessage("Update failed: " + e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.NOT_FOUND);
            
        } catch (IllegalStateException e) {
            baseResponse.setStatus(HttpStatus.BAD_REQUEST.value());
            baseResponse.setMessage("Update failed: " + e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.BAD_REQUEST);
            
        } catch (Exception e) {
            baseResponse.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            baseResponse.setMessage("An unexpected error occurred during status update: " + e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @PreAuthorize("hasAnyAuthority('SUPERADMIN', 'CUSTOMER')")
    @GetMapping("/")
    public ResponseEntity<BaseResponse<List<TopUpResponse>>> getAllTopUps() {
        var baseResponse = new BaseResponse<List<TopUpResponse>>();
        
        try {
            List<TopUpResponse> allTransactions = topUpService.getAllTopUpTransactions();
            
            baseResponse.setStatus(HttpStatus.OK.value());
            baseResponse.setData(allTransactions);
            baseResponse.setMessage("All Top-Up transactions retrieved successfully");
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.OK);
        } catch (Exception e) {
            baseResponse.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            baseResponse.setMessage("An unexpected error occurred while retrieving all top-ups: " + e.getMessage());
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @PreAuthorize("hasAuthority('CUSTOMER')")
    @GetMapping("/history/{id}")
    public ResponseEntity<BaseResponse<List<TopUpResponse>>> getCustomerHistory(
            @PathVariable("id") UUID customerId) {
        
        var baseResponse = new BaseResponse<List<TopUpResponse>>();
        
        List<TopUpResponse> history = topUpService.getCustomerTransactions(customerId);
        
        baseResponse.setStatus(HttpStatus.OK.value());
        baseResponse.setData(history);
        baseResponse.setMessage("Top-Up history retrieved successfully");
        baseResponse.setTimestamp(new Date());
        return new ResponseEntity<>(baseResponse, HttpStatus.OK);
    }
    
    @PreAuthorize("hasAuthority('SUPERADMIN')")
    @GetMapping("/{id}")
    public ResponseEntity<BaseResponse<TopUpResponse>> getTransactionById(@PathVariable("id") UUID id) {
        var baseResponse = new BaseResponse<TopUpResponse>();
        
        try {
            TopUpResponse transaction = topUpService.getTransactionById(id);
            
            baseResponse.setStatus(HttpStatus.OK.value());
            baseResponse.setData(transaction);
            baseResponse.setMessage("Top-Up transaction retrieved successfully");
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.OK);
            
        } catch (NoSuchElementException e) {
            baseResponse.setStatus(HttpStatus.NOT_FOUND.value());
            baseResponse.setMessage("Transaction with ID " + id + " not found.");
            baseResponse.setTimestamp(new Date());
            return new ResponseEntity<>(baseResponse, HttpStatus.NOT_FOUND);
        }
    }

    @PreAuthorize("hasAuthority('SUPERADMIN')")
    @DeleteMapping("/delete/{id}")
    public ResponseEntity<BaseResponse<String>> softDeleteTransaction(@PathVariable("id") UUID id) {
        var baseResponse = new BaseResponse<String>();

        try {
            topUpService.softDeleteTransaction(id);
            
            baseResponse.setStatus(HttpStatus.OK.value());
            baseResponse.setMessage("Top-Up transaction successfully soft-deleted.");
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