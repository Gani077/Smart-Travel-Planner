package in.travel.planner;

import org.springframework.data.jpa.repository.*;
import java.util.List;

interface AllocationRepository extends JpaRepository<Allocation, Long> {
    List<Allocation> findByTripIdOrderById(long tripId);
}
