package in.travel.planner;

import java.math.BigDecimal;
import java.time.*;
import java.security.Principal;
import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/trips/{tripId}")
class PlanController {
    record MemberForm(@NotBlank @Size(max=80) String name) {}
    record MemberView(long id, String name, boolean organiser) {}
    record ActivityForm(@NotBlank @Size(max=100) String title, @NotNull LocalDate date,
                        @NotNull LocalTime time, @NotBlank @Size(max=120) String place,
                        @PositiveOrZero @Digits(integer=10,fraction=2) BigDecimal estimate, boolean done) {}
    record ActivityView(long id, String title, LocalDate date, LocalTime time, String place,
                        BigDecimal estimate, boolean done) {}
    record BudgetForm(@NotNull @Size(min=5,max=5)
                      Map<String,@NotNull @PositiveOrZero @Digits(integer=10,fraction=2) BigDecimal> allocations) {}
    record Category(String category, BigDecimal planned, BigDecimal actual) {}
    record BudgetView(List<Category> categories, BigDecimal unallocated, BigDecimal spent,
                      BigDecimal remaining, BigDecimal usage, boolean overBudget) {}

    private final PlanService plan;
    PlanController(PlanService plan) { this.plan = plan; }

    @GetMapping("/members")
    List<MemberView> members(Principal p, @PathVariable long tripId) { return plan.members(p,tripId); }

    @PostMapping("/members") @ResponseStatus(HttpStatus.CREATED)
    MemberView add(Principal p, @PathVariable long tripId, @Valid @RequestBody MemberForm form) {
        return plan.saveMember(p,tripId,null,form);
    }

    @PutMapping("/members/{id}")
    MemberView rename(Principal p, @PathVariable long tripId, @PathVariable long id, @Valid @RequestBody MemberForm form) {
        return plan.saveMember(p,tripId,id,form);
    }

    @DeleteMapping("/members/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(Principal p, @PathVariable long tripId, @PathVariable long id) { plan.removeMember(p,tripId,id); }

    @GetMapping("/itinerary")
    List<ActivityView> itinerary(Principal p, @PathVariable long tripId) { return plan.itinerary(p,tripId); }

    @PostMapping("/itinerary") @ResponseStatus(HttpStatus.CREATED)
    ActivityView create(Principal p, @PathVariable long tripId, @Valid @RequestBody ActivityForm form) {
        return plan.saveActivity(p,tripId,null,form);
    }

    @PutMapping("/itinerary/{id}")
    ActivityView update(Principal p, @PathVariable long tripId, @PathVariable long id, @Valid @RequestBody ActivityForm form) {
        return plan.saveActivity(p,tripId,id,form);
    }

    @DeleteMapping("/itinerary/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(Principal p, @PathVariable long tripId, @PathVariable long id) { plan.deleteActivity(p,tripId,id); }

    @GetMapping("/budgets")
    BudgetView budgets(Principal p, @PathVariable long tripId) { return plan.budgets(p,tripId); }

    @PutMapping("/budgets")
    BudgetView allocate(Principal p, @PathVariable long tripId, @Valid @RequestBody BudgetForm form) {
        return plan.allocate(p,tripId,form);
    }
}
