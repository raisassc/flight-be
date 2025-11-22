package apap.ti._5.flight_2306165755_be.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import apap.ti._5.flight_2306165755_be.model.TopUpTransaction;

@Repository
public interface TopUpTransactionRepository extends JpaRepository<TopUpTransaction, UUID> {
    List<TopUpTransaction> findByEndUserId(UUID endUserId);
}