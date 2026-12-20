package in.travel.planner;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "expense_shares")
public class Share {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    Long expenseId;
    Long memberId;
    @Column(precision = 12, scale = 2)
    BigDecimal amount;
}
