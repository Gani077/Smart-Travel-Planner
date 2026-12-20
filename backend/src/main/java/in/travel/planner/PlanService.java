package in.travel.planner;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.Principal;
import java.util.*;
import org.slf4j.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import in.travel.planner.PlanController.*;

@Service
@Transactional(readOnly = true)
class PlanService {
    private static final Logger log = LoggerFactory.getLogger(PlanService.class);
    private final TripService trips;
    private final MemberRepository members;
    private final ActivityRepository activities;
    private final AllocationRepository plans;
    private final ExpenseRepository expenses;
    private final ShareRepository shares;
    private final SettlementRepository settlements;

    PlanService(TripService trips, MemberRepository members, ActivityRepository activities, AllocationRepository plans,
                ExpenseRepository expenses, ShareRepository shares, SettlementRepository settlements) {
        this.trips = trips;
        this.members = members;
        this.activities = activities;
        this.plans = plans;
        this.expenses = expenses;
        this.shares = shares;
        this.settlements = settlements;
    }

    private MemberView view(Member m) { return new MemberView(m.id,m.name,m.organiser); }

    public List<MemberView> members(Principal p, long tripId) {
        trips.owned(p,tripId);
        return members.findByTripIdOrderById(tripId).stream().map(this::view).toList();
    }

    @Transactional
    public MemberView saveMember(Principal p, long tripId, Long id, MemberForm form) {
        trips.lock(p,tripId);
        var m = id == null ? new Member() : members.findByIdAndTripId(id,tripId).orElseThrow(Problem::missing);
        m.tripId = tripId;
        m.name = form.name().strip();
        members.save(m);
        log.info("Saved member trip={} id={}",tripId,m.id);
        return view(m);
    }

    @Transactional
    public void removeMember(Principal p, long tripId, long id) {
        trips.lock(p,tripId);
        var member = members.findByIdAndTripId(id,tripId).orElseThrow(Problem::missing);
        if (member.organiser) throw Problem.conflict("The organiser must stay in the trip.");
        if (expenses.existsByPayerId(id) || shares.existsByMemberId(id) || settlements.existsBySenderIdOrReceiverId(id,id))
            throw Problem.conflict("A bill or repayment still references this traveller.");
        members.delete(member);
        log.info("Removed member trip={} id={}",tripId,id);
    }

    private ActivityView view(Activity a) {
        return new ActivityView(a.id,a.title,a.activityDate,a.activityTime,a.place,a.estimate,a.done);
    }

    public List<ActivityView> itinerary(Principal p, long tripId) {
        trips.owned(p,tripId);
        return activities.findByTripIdOrderByActivityDateAscActivityTimeAscIdAsc(tripId).stream().map(this::view).toList();
    }

    @Transactional
    public ActivityView saveActivity(Principal p, long tripId, Long id, ActivityForm form) {
        var trip = trips.lock(p,tripId);
        TripService.checkDate(trip,form.date());
        var a = id == null ? new Activity() : activities.findByIdAndTripId(id,tripId).orElseThrow(Problem::missing);
        a.tripId = tripId;
        a.title = form.title().strip();
        a.activityDate = form.date();
        a.activityTime = form.time().withNano(0);
        a.place = form.place().strip();
        a.estimate = form.estimate();
        a.done = form.done();
        activities.save(a);
        log.info("Saved activity trip={} id={}",tripId,a.id);
        return view(a);
    }

    @Transactional
    public void deleteActivity(Principal p, long tripId, long id) {
        trips.lock(p,tripId);
        activities.delete(activities.findByIdAndTripId(id,tripId).orElseThrow(Problem::missing));
        log.info("Deleted activity trip={} id={}",tripId,id);
    }

    @Transactional
    public BudgetView allocate(Principal p, long tripId, BudgetForm form) {
        var trip = trips.lock(p,tripId);
        var amounts = form.allocations();
        if (!amounts.keySet().containsAll(TripService.CATEGORIES))
            throw Problem.invalid("allocations","Use all five categories.");
        var total = amounts.values().stream().reduce(BigDecimal.ZERO,BigDecimal::add);
        if (total.compareTo(trip.budget) > 0)
            throw Problem.invalid("allocations","The plan exceeds the trip budget.");
        for (var plan : plans.findByTripIdOrderById(tripId)) plan.planned = amounts.get(plan.category);
        log.info("Updated allocations trip={}",tripId);
        return summary(trip);
    }

    public BudgetView budgets(Principal p, long tripId) { return summary(trips.owned(p,tripId)); }

    private BudgetView summary(Trip trip) {
        var actual = new HashMap<String,BigDecimal>();
        var spent = BigDecimal.ZERO;
        for (var bill : expenses.findByTripIdOrderByExpenseDateDescIdDesc(trip.id)) {
            actual.merge(bill.category,bill.amount,BigDecimal::add);
            spent = spent.add(bill.amount);
        }
        var unallocated = trip.budget;
        var categories = new ArrayList<Category>();
        for (var plan : plans.findByTripIdOrderById(trip.id)) {
            categories.add(new Category(plan.category,plan.planned,actual.getOrDefault(plan.category,BigDecimal.ZERO)));
            unallocated = unallocated.subtract(plan.planned);
        }
        if (trip.budget.signum() <= 0) throw Problem.invalid("budget","Use a positive budget.");
        var usage = spent.movePointRight(2).divide(trip.budget,2,RoundingMode.HALF_UP);
        return new BudgetView(categories,unallocated,spent,trip.budget.subtract(spent),usage,spent.compareTo(trip.budget)>0);
    }
}
