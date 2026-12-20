package in.travel.planner;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    String name;
    String email;
    java.time.LocalDateTime demoUntil;
    String passwordHash;
}
