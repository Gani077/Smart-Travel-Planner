package in.travel.planner;

import org.springframework.data.jpa.repository.*;
import java.util.List;
import java.util.Optional;

interface ExpenseRepository extends JpaRepository<Expense, Long> {
    List<Expense> findByTripIdOrderByExpenseDateDescIdDesc(long tripId);
    Optional<Expense> findByIdAndTripId(long id, long tripId);
    boolean existsByPayerId(long id);
    @Modifying
    @Query("delete from Expense e where e.tripId = :tripId")
    void clearTrip(long tripId);
}
