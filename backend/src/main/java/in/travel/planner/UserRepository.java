package in.travel.planner;

import org.springframework.data.jpa.repository.*;
import java.util.Optional;

interface UserRepository extends JpaRepository<User, Long> {
    java.util.List<User> findTop20ByDemoUntilBefore(java.time.LocalDateTime now);
    Optional<User> findByEmail(String email);
}
