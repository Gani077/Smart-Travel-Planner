package in.travel.planner;

import org.springframework.data.jpa.repository.*;
import java.util.List;

interface ShareRepository extends JpaRepository<Share, Long> {
    @Query("select s from Share s, Expense e where s.expenseId = e.id and e.tripId = :tripId order by s.memberId")
    List<Share> forTrip(long tripId);
    boolean existsByMemberId(long id);
    @Modifying
    @Query("delete from Share s where s.expenseId = :id")
    void clearExpense(long id);
}
