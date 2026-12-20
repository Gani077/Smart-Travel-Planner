package in.travel.planner;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "budget_categories")
public class Allocation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    Long tripId;
    String category;
    @Column(precision = 12, scale = 2)
    BigDecimal planned;
}
