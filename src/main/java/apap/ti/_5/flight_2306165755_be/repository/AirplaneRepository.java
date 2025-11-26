package apap.ti._5.flight_2306165755_be.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import apap.ti._5.flight_2306165755_be.model.Airplane;
import java.util.Optional;

public interface AirplaneRepository extends JpaRepository<Airplane, String> {
    List<Airplane> findAll();
    List<Airplane> findAllByIsDeletedIsFalse();
    Optional<Airplane> findById(String id);
    Optional<Airplane> findByIdAndIsDeletedIsFalse(String id);

    @Query(value = """
        SELECT a.* FROM airplanes a
        JOIN airlines al ON al.id = a.airline_id
        WHERE 
            (:keyword IS NULL 
                OR a.id::text ILIKE CONCAT('%', :keyword, '%')
                OR LOWER(a.model) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(al.name) LIKE LOWER(CONCAT('%', :keyword, '%')))
            AND (:year IS NULL OR a.manufacture_year = :year)
            AND (:airlineId IS NULL OR a.airline_id = :airlineId)
            AND (
                :status IS NULL 
                OR :status = 'All'
                OR (:status = 'Active' AND a.is_deleted = false)
                OR (:status = 'Cancelled' AND a.is_deleted = true)
            )
    """, nativeQuery = true)
    List<Airplane> findFilteredAirplanes(
            @Param("keyword") String keyword,
            @Param("year") Integer year,
            @Param("airlineId") String airlineId,
            @Param("status") String status
    );

}
