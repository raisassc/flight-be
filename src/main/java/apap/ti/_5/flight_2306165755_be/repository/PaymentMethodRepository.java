package apap.ti._5.flight_2306165755_be.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import apap.ti._5.flight_2306165755_be.model.PaymentMethod;

import java.util.List;
import java.util.UUID;

@Repository
public interface PaymentMethodRepository extends JpaRepository<PaymentMethod, UUID> {
    List<PaymentMethod> findByMethodNameAndStatus(String methodName, PaymentMethod.Status status);
    List<PaymentMethod> findByStatus(PaymentMethod.Status status);
}
