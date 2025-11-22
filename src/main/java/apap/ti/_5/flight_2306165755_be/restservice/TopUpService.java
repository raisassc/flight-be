package apap.ti._5.flight_2306165755_be.restservice;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import apap.ti._5.flight_2306165755_be.model.PaymentMethod;
import apap.ti._5.flight_2306165755_be.model.TopUpTransaction;
import apap.ti._5.flight_2306165755_be.model.TopUpTransaction.TransactionStatus;
import apap.ti._5.flight_2306165755_be.repository.PaymentMethodRepository;
import apap.ti._5.flight_2306165755_be.repository.TopUpTransactionRepository;
import apap.ti._5.flight_2306165755_be.restdto.request.topup.CreateTopUp;
import apap.ti._5.flight_2306165755_be.restdto.request.topup.UpdateTopUp;
import apap.ti._5.flight_2306165755_be.restdto.response.TopUpResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.UserTopUpResponse;
import apap.ti._5.flight_2306165755_be.security.jwt.JwtUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class TopUpService {

    private final TopUpTransactionRepository transactionRepository;
    private final PaymentMethodRepository paymentMethodRepository;
    private final JwtUtils jwtUtils;
    private RoleService roleService;
    private final ExternalApiService externalApiService;

    public TopUpService(TopUpTransactionRepository transactionRepository, 
                        PaymentMethodRepository paymentMethodRepository, JwtUtils jwtUtils, 
                        RoleService roleService, ExternalApiService externalApiService) {
        this.transactionRepository = transactionRepository;
        this.paymentMethodRepository = paymentMethodRepository;
        this.jwtUtils = jwtUtils;
        this.roleService = roleService;
        this.externalApiService = externalApiService;
    }

    public List<TopUpResponse> getAllTopUpTransactions() {
        String token = jwtUtils.getTokenFromContext();
        if (token == null) {
            throw new RuntimeException("Authorization token not found. User not authenticated.");
        }
        if(!roleService.isSuperAdmin(token) && !roleService.isCustomer(token)){
            throw new RuntimeException("User not authorized. Only Superadmin can view all transactions.");
        }

        if(roleService.isCustomer(token)){
            return getCustomerTransactions(jwtUtils.getIdFromJwtToken(token));
        }
        
        return transactionRepository.findAll().stream()
                .filter(t -> t.getDeletedAt() == null)
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    public TopUpResponse createTopUp(CreateTopUp request) {
        String token = jwtUtils.getTokenFromContext();
        if (token == null) {
            throw new RuntimeException("Authorization token not found. User not authenticated.");
        }
        if(!roleService.isCustomer(token)){
            throw new RuntimeException("User not authorized to add balance. Please login as Customer");
        }
        UUID currentUserIdFromAuth = jwtUtils.getIdFromJwtToken(token);
        PaymentMethod method = paymentMethodRepository.findById(request.getPaymentMethodId())
                .orElseThrow(() -> new NoSuchElementException("Payment Method tidak ditemukan"));

        if (method.getStatus() != PaymentMethod.Status.ACTIVE) {
            throw new IllegalArgumentException("Payment Method tidak aktif");
        }

        TopUpTransaction transaction = new TopUpTransaction();
        transaction.setEndUserId(currentUserIdFromAuth);
        transaction.setAmount(request.getAmount());
        transaction.setPaymentMethod(method);
        transaction.setStatus(TransactionStatus.PENDING);
        
        TopUpTransaction savedTransaction = transactionRepository.save(transaction);

        return convertToResponse(savedTransaction);
    }

    public TopUpResponse updateStatus(UUID transactionId, UpdateTopUp request) {
        String token = jwtUtils.getTokenFromContext();
        if (token == null) {
            throw new RuntimeException("Authorization token not found. User not authenticated.");
        }
        if(!roleService.isSuperAdmin(token)){
            throw new RuntimeException("User not authorized to update transaction status.");
        }
        TopUpTransaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new NoSuchElementException("Transaksi tidak ditemukan"));

        if (transaction.getStatus() != TransactionStatus.PENDING) {
            throw new IllegalStateException("Transaksi sudah diverifikasi sebelumnya.");
        }

        TransactionStatus newStatus = request.getNewStatus();

        if (newStatus == TransactionStatus.SUCCESS) {
            UserTopUpResponse topUpResult = externalApiService.executeTopUp(
                transaction.getEndUserId(),
                transaction.getAmount()
            );

            if (topUpResult!=null) {
                transaction.setStatus(TransactionStatus.SUCCESS);
            } else {
                throw new RuntimeException("Top up execution failed: response is null");
            }
        }
        else{
            transaction.setStatus(newStatus);
        }
        

        TopUpTransaction updatedTransaction = transactionRepository.save(transaction);
        return convertToResponse(updatedTransaction);
    }
    
    public TopUpResponse getTransactionById(UUID transactionId) {
        String token = jwtUtils.getTokenFromContext();
        if (token == null) {
            throw new RuntimeException("Authorization token not found. User not authenticated.");
        }
        if(!roleService.isSuperAdmin(token)){
            throw new RuntimeException("User not authorized to update transaction status.");
        }
        TopUpTransaction transaction = transactionRepository.findById(transactionId)
            .orElseThrow(() -> new NoSuchElementException("Transaksi tidak ditemukan"));
        
        if (transaction.getDeletedAt() != null) {
            throw new NoSuchElementException("Transaksi tidak ditemukan");
        }
        
        return convertToResponse(transaction);
    }
    
    public List<TopUpResponse> getCustomerTransactions(UUID customerId) {
        return transactionRepository.findByEndUserId(customerId).stream()
            .filter(t -> t.getDeletedAt() == null)
            .map(this::convertToResponse)
            .collect(Collectors.toList());
    }

    public void softDeleteTransaction(UUID transactionId) {
        String token = jwtUtils.getTokenFromContext();
        if (token == null) {
            throw new RuntimeException("Authorization token not found. User not authenticated.");
        }
        if(!roleService.isSuperAdmin(token)){
            throw new RuntimeException("User not authorized to update transaction status.");
        }
        TopUpTransaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new NoSuchElementException("Transaksi tidak ditemukan"));
        
        transaction.setDeletedAt(LocalDateTime.now());
        transactionRepository.save(transaction);
    }
    
    private TopUpResponse convertToResponse(TopUpTransaction transaction) {
        TopUpResponse response = new TopUpResponse();
        response.setTransactionId(transaction.getTransactionId());
        response.setEndUserId(transaction.getEndUserId());
        response.setAmount(transaction.getAmount());
        response.setStatus(transaction.getStatus());
        response.setCreatedAt(transaction.getCreatedAt());
        response.setUpdatedAt(transaction.getUpdatedAt());
        PaymentMethod method = transaction.getPaymentMethod();
        response.setPaymentMethodId(method.getPaymentMethodId());
        response.setPaymentMethodDisplayName(method.getMethodName() + " - " + method.getProvider());

        return response;
    }
}