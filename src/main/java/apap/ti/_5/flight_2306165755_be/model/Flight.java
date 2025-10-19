package apap.ti._5.flight_2306165755_be.model;

import java.time.LocalDateTime;

import org.attoparser.dom.Text;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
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
@Table(name="flights")
public class Flight {
    @Id
    private String id;

    @Column(name = "id_airline")
    private String airlineId;

    @Column(name = "airplane_id")
    private String airplaneId;

    @Column
    private String originAirportCode;

    @Column
    private String destinationAirportCode;

    @Column
    private LocalDateTime departureTime;

    @Column
    private LocalDateTime arrivalTime;

    @Column
    private String terminal;

    @Column
    private String gate;

    @Column
    private int baggageAllowance;

    @Column
    private Text facilities;

    @Column
    private int status;

    @OneToMany(mappedBy = "flightId", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<ClassFlight> classes;

    @Column
    private LocalDateTime createdAt;

    @Column
    private LocalDateTime updatedAt;

    @Column
    private Boolean isDeleted;
}
