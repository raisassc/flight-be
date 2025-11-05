package apap.ti._5.flight_2306165755_be.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.*;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
@Entity
@Table(name = "passengers")
public class Passenger {
    @Id
    @GeneratedValue
    @Column(name = "id")
    private UUID id;

    // ⬇️ Many-to-Many balik ke Booking
    @ManyToMany(mappedBy = "passengers")
    private List<Booking> bookings;

    @OneToMany(mappedBy = "passenger", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Seat> seatList;

    @Column
    private String fullname;

    @Column
    private LocalDate birthDate;

    @Column
    private int gender;

    @Column
    private String idPassport;

    @Column
    private LocalDateTime createdAt;

    @Column
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
