package apap.ti._5.flight_2306165755_be.restservice;

import java.util.List;
import java.util.stream.Collectors;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.time.LocalDateTime; 

import org.springframework.stereotype.Service;
import apap.ti._5.flight_2306165755_be.model.PaymentMethod;
import apap.ti._5.flight_2306165755_be.repository.PaymentMethodRepository;
import apap.ti._5.flight_2306165755_be.restdto.request.PaymentMethod.CreatePaymentMethodReuqest;
import apap.ti._5.flight_2306165755_be.restdto.request.PaymentMethod.UpdatePaymentMethodRequest;
import apap.ti._5.flight_2306165755_be.restdto.response.PaymentMethodResponse;
import apap.ti._5.flight_2306165755_be.security.jwt.JwtUtils;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentMethodService {
    private final PaymentMethodRepository paymentMethodRepository;
    private final RoleService roleService;
    private final JwtUtils jwtUtils;

    private PaymentMethodResponse convertToResponse(PaymentMethod method) {
        PaymentMethodResponse response = new PaymentMethodResponse();
        response.setPaymentMethodId(method.getPaymentMethodId());
        response.setMethodName(method.getMethodName());
        response.setProvider(method.getProvider());
        response.setStatus(method.getStatus());
        response.setCreatedAt(method.getCreatedAt());
        response.setUpdatedAt(method.getUpdatedAt());
        return response;
    }

    public PaymentMethodResponse createPaymentMethod(CreatePaymentMethodReuqest request) {
        String token = jwtUtils.getTokenFromContext();
        if (token == null) {
            throw new RuntimeException("Authorization token not found. User not authenticated.");
        }
        if(!roleService.isSuperAdmin(token)){
            throw new RuntimeException("User not authorized to delete this reply");
        }
        PaymentMethod method = new PaymentMethod();
        method.setMethodName(request.getMethodName());
        method.setProvider(request.getProvider());
        method.setStatus(PaymentMethod.Status.ACTIVE);
        PaymentMethod savedMethod = paymentMethodRepository.save(method);
        return convertToResponse(savedMethod);
    }

    public PaymentMethodResponse updatePaymentMethodStatus(UUID methodId, UpdatePaymentMethodRequest request) {
        String token = jwtUtils.getTokenFromContext();
        if (token == null) {
            throw new RuntimeException("Authorization token not found. User not authenticated.");
        }
        if(!roleService.isSuperAdmin(token)){
            throw new RuntimeException("User not authorized");
        }
        PaymentMethod method = paymentMethodRepository.findById(methodId)
                .orElseThrow(() -> new NoSuchElementException("Payment Method dengan ID " + methodId + " tidak ditemukan"));

        method.setStatus(request.getNewStatus());
        return convertToResponse(paymentMethodRepository.save(method));
    }

    public List<PaymentMethodResponse> getAllPaymentMethods() {
        String token = jwtUtils.getTokenFromContext();
        if (token == null) {
            throw new RuntimeException("Authorization token not found. User not authenticated.");
        }
        if(!roleService.isSuperAdmin(token)){
            throw new RuntimeException("User not authorized");}

       return paymentMethodRepository.findAll().stream()
            .filter(pm -> pm.getDeletedAt() == null) 
            .map(this::convertToResponse)
            .collect(Collectors.toList());
    }

    public PaymentMethodResponse getPaymentMethodById(UUID methodId) {
        String token = jwtUtils.getTokenFromContext();
        if (token == null) {
            throw new RuntimeException("Authorization token not found. User not authenticated.");
        }
        if (!roleService.isSuperAdmin(token)) {
            throw new RuntimeException("User not authorized");
        }

        PaymentMethod method = paymentMethodRepository.findById(methodId)
                .orElseThrow(() -> new NoSuchElementException("Payment Method dengan ID " + methodId + " tidak ditemukan"));
        
        if (method.getDeletedAt() != null) {
             throw new NoSuchElementException("Payment Method dengan ID " + methodId + " sudah dihapus");
        }

        return convertToResponse(method);
    }

    public void softDeletePaymentMethod(UUID methodId) {
        String token = jwtUtils.getTokenFromContext();
        if (token == null) {
            throw new RuntimeException("Authorization token not found. User not authenticated.");
        }
        if(!roleService.isSuperAdmin(token)){
            throw new RuntimeException("User not authorized");
        }
        PaymentMethod method = paymentMethodRepository.findById(methodId)
                .orElseThrow(() -> new NoSuchElementException("Payment Method dengan ID " + methodId + " tidak ditemukan"));
        method.setDeletedAt(LocalDateTime.now());
        paymentMethodRepository.save(method); 
    }
}