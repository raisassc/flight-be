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
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(exclude = {"seats"}) 
@ToString(callSuper = true, exclude = {"seats"})
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder=true)
@Entity
@Table(name="classFlights")
public class ClassFlight {
    @Id
    @GeneratedValue
    @Column(name = "id")
    private Integer id;

    @ManyToOne
    @JoinColumn(name="flight_id", referencedColumnName = "id")
    private Flight flight;

    @Column
    private String classType;

    @Column
    private int seatCapacity;

    @OneToMany(mappedBy = "classFlight", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Seat> classSeats;

    @Column
    private int availableSeats;

    @Column
    private Float price;
}
