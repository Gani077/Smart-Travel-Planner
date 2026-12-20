package in.travel.planner;

import org.springframework.data.jpa.repository.*;
import java.util.List;
import java.util.Optional;

interface ActivityRepository extends JpaRepository<Activity, Long> {
    List<Activity> findByTripIdOrderByActivityDateAscActivityTimeAscIdAsc(long tripId);
    Optional<Activity> findByIdAndTripId(long id, long tripId);
}
