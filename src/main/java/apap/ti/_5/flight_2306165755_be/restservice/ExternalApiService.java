package apap.ti._5.flight_2306165755_be.restservice;

import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import apap.ti._5.flight_2306165755_be.restdto.request.topup.TopUpRequestDTO;
import apap.ti._5.flight_2306165755_be.restdto.response.BillResponseDTO;
import apap.ti._5.flight_2306165755_be.restdto.response.UserTopUpResponse;
import jakarta.servlet.http.HttpServletRequest;

@Service
public class ExternalApiService {

    @Autowired
    private RestTemplate restTemplate;

    @Value("${EXTERNAL_ACCOMODATION_BE_URL}")
    private String accommodationBaseUrl; 

    @Value("${EXTERNAL_ACCOMMODATION_API_KEY}") 
    private String accommodationApiKey;

    @Value("${EXTERNAL_BILLING_BE_URL}") 
    private String billingBaseUrl;

    @Value("${EXTERNAL_BILLING_API_KEY}") 
    private String billingApiKey;

    private static final String TOP_UP_ENDPOINT = "/api/customers/{id}/balance";
    private static final String BILL_CREATE_ENDPOINT = "/api/bill/create";

    private HttpHeaders createHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-API-KEY", accommodationApiKey);
        // headers.set("X-Internal-Passkey", internalPasskey);
        headers.setContentType(MediaType.APPLICATION_JSON);

        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                headers.set("Authorization", authHeader);
            }
        }
        return headers;
    }

    private HttpHeaders createHeadersBill() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            headers.set("X-API-KEY", billingApiKey);
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                headers.set("Authorization", authHeader);
            }
        }
        return headers;
    }


    public UserTopUpResponse executeTopUp(UUID customerId, Long amount) {
        
        String url = accommodationBaseUrl + TOP_UP_ENDPOINT.replace("{id}", customerId.toString());
        TopUpRequestDTO requestBody = new TopUpRequestDTO(amount);
        
        HttpEntity<TopUpRequestDTO> entity = new HttpEntity<>(requestBody, createHeaders());
        
        try {
            ResponseEntity<UserTopUpResponse> response = restTemplate.exchange(
                url, 
                HttpMethod.PUT, 
                entity, 
                UserTopUpResponse.class
            );

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return response.getBody();
            } else {
                return null;
            }

        } catch (HttpClientErrorException e) {
            System.err.println("HTTP Client Error during Top-up: " + e.getRawStatusCode() + " - " + e.getResponseBodyAsString());
            return null;
        } catch (Exception e) {
            System.err.println("General Error during Top-up: " + e.getMessage());
            return null;
        }
    }

    public BillResponseDTO createBill(Map<String, Object> payload) {
        
        String url = billingBaseUrl + BILL_CREATE_ENDPOINT;
        
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, createHeadersBill());
        
        try {
            ResponseEntity<BillResponseDTO> response = restTemplate.exchange(
                url, 
                HttpMethod.POST, 
                entity, 
                BillResponseDTO.class
            );

            if (response.getStatusCode().equals(HttpStatus.CREATED) && response.getBody() != null) {
                return response.getBody();
            } else {
                System.err.println("Billing Service returned non-CREATED status: " + response.getStatusCode());
                return null;
            }

        } catch (HttpClientErrorException e) {
            System.err.println("HTTP Client Error creating bill: " + e.getRawStatusCode() + " - " + e.getResponseBodyAsString());
            return null;
        } catch (Exception e) {
            System.err.println("General Error creating bill: " + e.getMessage());
            return null;
        }
    }
}