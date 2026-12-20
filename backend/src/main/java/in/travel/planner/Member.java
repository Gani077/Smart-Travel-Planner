package in.travel.planner;

import jakarta.persistence.*;

@Entity
@Table(name = "trip_members")
public class Member {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    Long tripId;
    String name;
    boolean organiser;
}
