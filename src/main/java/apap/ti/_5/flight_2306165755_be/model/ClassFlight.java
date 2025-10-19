package apap.ti._5.flight_2306165755_be.model;

import java.text.DecimalFormat;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder=true)
@Entity
@Table(name="classFlights")
public class ClassFlight {
    @Id
    @GeneratedValue
    private int id;

    @Column(name = "id_flight")
    private String flightId;

    @Column
    private String classType;

    @Column
    private int seatCapacity;

    @OneToMany(mappedBy = "classFlightId", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Seat> classSeats;

    @Column
    private int availableSeats;

    @Column
    private Float price;
}
