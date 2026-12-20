package in.travel.planner;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name = "expenses")
public class Expense {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    Long tripId;
    Long payerId;
    String submissionId;
    String title;
    String category;
    String note;
    LocalDate expenseDate;
    @Column(precision = 12, scale = 2)
    BigDecimal amount;
}
