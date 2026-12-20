package in.travel.planner;

import java.security.Principal;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@org.springframework.context.annotation.Profile("!import")
@RestController
@RequestMapping("/api")
class DashboardController {
    private final SnapshotService snapshots;
    private final TripService trips;
    private final DemoService demos;

    DashboardController(SnapshotService snapshots, DemoService demos, TripService trips) {
        this.trips = trips;
        this.snapshots = snapshots;
        this.demos = demos;
    }

    @GetMapping("/dashboard")
    TripService.Dashboard dashboard(Principal p) { return trips.dashboard(p); }

    @GetMapping("/health")
    Map<String,String> health() { return Map.of("status","UP"); }

    @PostMapping("/auth/demo")
    DemoService.Demo demo() { return demos.start(); }

    @GetMapping("/trips/{id}/snapshot")
    SnapshotService.Snapshot details(Principal p, @PathVariable long id) {
        return snapshots.read(p,id);
    }
}
