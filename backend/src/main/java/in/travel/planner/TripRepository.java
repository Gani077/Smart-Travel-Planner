package in.travel.planner;

import org.springframework.data.jpa.repository.*;
import java.util.List;
import java.util.Optional;

interface TripRepository extends JpaRepository<Trip, Long> {
    List<Trip> findByOwnerIdOrderByStartDateAscIdAsc(long owner);
    Optional<Trip> findByIdAndOwnerId(long id, long owner);

    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Trip t where t.id = :id and t.ownerId = :owner")
    Optional<Trip> lockOwned(long id, long owner);
}
