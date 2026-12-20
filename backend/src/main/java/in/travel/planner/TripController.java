package in.travel.planner;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/trips")
class TripController {
    record TripForm(@NotBlank @Size(max=100) String title, @NotBlank @Size(max=100) String origin,
                    @NotBlank @Size(max=100) String destination, @NotNull LocalDate startDate,
                    @NotNull LocalDate endDate, @NotNull @Positive @Digits(integer=10,fraction=2) BigDecimal budget,
                    @Size(max=500) String notes) {}
    record TripView(long id, String title, String origin, String destination, LocalDate startDate,
                    LocalDate endDate, BigDecimal budget, String notes, String status) {}

    private final TripService trips;
    TripController(TripService trips) { this.trips = trips; }

    @GetMapping List<TripView> list(Principal p) { return trips.list(p); }

    @GetMapping("/{id}")
    TripView get(Principal p, @PathVariable long id) { return trips.view(trips.owned(p,id)); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    TripView create(Principal p, @Valid @RequestBody TripForm form) { return trips.save(p,null,form); }

    @PutMapping("/{id}")
    TripView update(Principal p, @PathVariable long id, @Valid @RequestBody TripForm form) {
        return trips.save(p,id,form);
    }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(Principal p, @PathVariable long id) { trips.delete(p,id); }
}
