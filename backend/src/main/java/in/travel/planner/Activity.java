package in.travel.planner;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name = "itineraries")
public class Activity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    Long tripId;
    String title;
    String place;
    LocalDate activityDate;
    LocalTime activityTime;
    @Column(precision = 12, scale = 2)
    BigDecimal estimate;
    boolean done;
}
