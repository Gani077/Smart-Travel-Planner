package in.travel.planner;

import jakarta.persistence.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name = "settlements")
public class Settlement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    Long tripId;
    Long senderId;
    Long receiverId;
    @Column(precision = 15, scale = 2)
    BigDecimal amount;
    String confirmationId;
    LocalDateTime confirmedAt;
}
