package in.travel.planner;

import java.security.Principal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class SnapshotService {
    record Snapshot(TripController.TripView trip, List<PlanController.MemberView> members,
                    List<PlanController.ActivityView> activities, PlanController.BudgetView budget,
                    List<FinanceController.BillView> bills, FinanceController.Ledger balances,
                    List<FinanceController.Receipt> history) {}

    private final TripService trips;
    private final PlanService plan;
    private final FinanceService finance;

    SnapshotService(TripService trips, PlanService plan, FinanceService finance) {
        this.trips = trips;
        this.plan = plan;
        this.finance = finance;
    }

    // All panels should show the same database snapshot.
    @Transactional(readOnly = true)
    public Snapshot read(Principal p, long id) {
        return new Snapshot(trips.view(trips.owned(p,id)), plan.members(p,id), plan.itinerary(p,id),
            plan.budgets(p,id), finance.expenses(p,id,null), finance.balances(p,id), finance.history(p,id));
    }
}
