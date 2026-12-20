package in.travel.planner;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name = "trips")
public class Trip {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    Long ownerId;
    String title;
    String origin;
    String destination;
    String notes;
    LocalDate startDate;
    LocalDate endDate;
    @Column(precision = 12, scale = 2)
    BigDecimal budget;
}
