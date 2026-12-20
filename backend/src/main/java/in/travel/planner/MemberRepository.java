package in.travel.planner;

import org.springframework.data.jpa.repository.*;
import java.util.List;
import java.util.Optional;

interface MemberRepository extends JpaRepository<Member, Long> {
    List<Member> findByTripIdOrderById(long tripId);
    Optional<Member> findByIdAndTripId(long id, long tripId);
}
