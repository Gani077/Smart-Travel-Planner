package in.travel.planner;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.*;
import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/trips/{tripId}")
class FinanceController {
    record BillForm(@NotBlank @Size(max=100) String title, @NotBlank String category,
                    @NotNull @Positive @Digits(integer=10,fraction=2) BigDecimal amount,
                    @NotNull LocalDate date, @NotNull @Positive Long payerId,
                    @NotEmpty List<@NotNull @Positive Long> participantIds, @Size(max=500) String note, UUID submissionId) {}
    record BillView(long id, String title, String category, BigDecimal amount, LocalDate date,
                    long payerId, Map<Long,BigDecimal> shares, String note) {}
    record Balance(long memberId, BigDecimal paid, BigDecimal share, BigDecimal net) {}
    record Ledger(List<Balance> members, List<Money.Transfer> suggestions) {}
    record Payment(@NotNull @Positive Long senderId, @NotNull @Positive Long receiverId,
                   @NotNull @Positive @Digits(integer=13,fraction=2) BigDecimal amount,
                   @NotNull UUID confirmationId) {}
    record Receipt(long id, long senderId, long receiverId, BigDecimal amount, Instant confirmedAt, String confirmationId) {}

    private final FinanceService finance;
    FinanceController(FinanceService finance) { this.finance = finance; }

    @GetMapping("/expenses")
    List<BillView> expenses(Principal p, @PathVariable long tripId, @RequestParam(required=false) String category) {
        return finance.expenses(p,tripId,category);
    }

    @PostMapping("/expenses") @ResponseStatus(HttpStatus.CREATED)
    BillView add(Principal p, @PathVariable long tripId, @Valid @RequestBody BillForm form) {
        return finance.saveExpense(p,tripId,null,form);
    }

    @PutMapping("/expenses/{id}")
    BillView edit(Principal p, @PathVariable long tripId, @PathVariable long id, @Valid @RequestBody BillForm form) {
        return finance.saveExpense(p,tripId,id,form);
    }

    @DeleteMapping("/expenses/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(Principal p, @PathVariable long tripId, @PathVariable long id) {
        finance.deleteExpense(p,tripId,id);
    }

    @GetMapping("/balances")
    Ledger balances(Principal p, @PathVariable long tripId) { return finance.balances(p,tripId); }

    @GetMapping("/settlements")
    List<Receipt> history(Principal p, @PathVariable long tripId) { return finance.history(p,tripId); }

    @PostMapping("/settlements")
    Receipt confirm(Principal p, @PathVariable long tripId, @Valid @RequestBody Payment payment) {
        return finance.confirm(p,tripId,payment);
    }
}
