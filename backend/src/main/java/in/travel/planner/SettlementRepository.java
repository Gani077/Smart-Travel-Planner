package in.travel.planner;

import org.springframework.data.jpa.repository.*;
import java.util.List;
import java.util.Optional;

interface SettlementRepository extends JpaRepository<Settlement, Long> {
    List<Settlement> findByTripIdOrderByIdDesc(long tripId);
    Optional<Settlement> findByTripIdAndConfirmationId(long tripId, String confirmationId);
    boolean existsBySenderIdOrReceiverId(long senderId, long receiverId);
    @Modifying
    @Query("delete from Settlement s where s.tripId = :tripId")
    void clearTrip(long tripId);
}
