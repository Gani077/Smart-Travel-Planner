package in.travel.planner;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.*;
import java.util.List;
import org.slf4j.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import in.travel.planner.TripController.*;

@Service
class TripService {
    static final List<String> CATEGORIES = List.of("Transport","Stay","Food","Activities","Other");
    static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final Logger log = LoggerFactory.getLogger(TripService.class);
    private final TripRepository trips;
    private final UserRepository users;
    private final MemberRepository members;
    private final AllocationRepository plans;
    private final ActivityRepository activities;
    private final ExpenseRepository expenses;
    private final SettlementRepository settlements;

    TripService(TripRepository trips, UserRepository users, MemberRepository members,
                AllocationRepository plans, ActivityRepository activities, ExpenseRepository expenses,
                SettlementRepository settlements) {
        this.trips = trips;
        this.users = users;
        this.members = members;
        this.plans = plans;
        this.activities = activities;
        this.expenses = expenses;
        this.settlements = settlements;
    }

    Trip owned(Principal p, long id) {
        return trips.findByIdAndOwnerId(id, Long.parseLong(p.getName())).orElseThrow(Problem::missing);
    }

    Trip lock(Principal p, long id) {
        return trips.lockOwned(id, Long.parseLong(p.getName())).orElseThrow(Problem::missing);
    }

    TripView view(Trip t) {
        var today = LocalDate.now(INDIA);
        String status = today.isBefore(t.startDate) ? "Upcoming" : today.isAfter(t.endDate) ? "Completed" : "Ongoing";
        return new TripView(t.id,t.title,t.origin,t.destination,t.startDate,t.endDate,t.budget,t.notes,status);
    }

    List<TripView> list(Principal p) {
        return trips.findByOwnerIdOrderByStartDateAscIdAsc(Long.parseLong(p.getName())).stream()
            .map(this::view).toList();
    }

    record Dashboard(List<TripView> trips, long upcoming) {}

    Dashboard dashboard(Principal p) {
        var rows = list(p);
        return new Dashboard(rows, rows.stream().filter(t -> "Upcoming".equals(t.status())).count());
    }

    static void checkDate(Trip trip, LocalDate date) {
        if (date.isBefore(trip.startDate) || date.isAfter(trip.endDate))
            throw Problem.invalid("date","All activities and bills must fall within the trip dates.");
    }

    @Transactional
    public TripView save(Principal p, Long id, TripForm form) {
        var trip = id == null ? new Trip() : lock(p,id);
        if (form.startDate().isAfter(form.endDate()) || form.startDate().getYear() < 1000 || form.endDate().getYear() > 9999)
            throw Problem.invalid("endDate","Use valid dates in order, including same-day trips.");
        trip.ownerId = Long.valueOf(p.getName());
        trip.title = form.title().strip();
        trip.origin = form.origin().strip();
        trip.destination = form.destination().strip();
        trip.notes = form.notes();
        trip.budget = form.budget();
        trip.startDate = form.startDate();
        trip.endDate = form.endDate();
        if (id == null) {
            var owner = users.findById(trip.ownerId).orElseThrow(Problem::missing);
            trips.save(trip);
            var member = new Member();
            member.tripId = trip.id;
            member.name = owner.name;
            member.organiser = true;
            members.save(member);
            for (String category : CATEGORIES) {
                var plan = new Allocation();
                plan.tripId = trip.id;
                plan.category = category;
                plan.planned = BigDecimal.ZERO;
                plans.save(plan);
            }
        } else {
            for (var item : activities.findByTripIdOrderByActivityDateAscActivityTimeAscIdAsc(id))
                checkDate(trip,item.activityDate);
            for (var bill : expenses.findByTripIdOrderByExpenseDateDescIdDesc(id))
                checkDate(trip,bill.expenseDate);
            var total = BigDecimal.ZERO;
            for (var plan : plans.findByTripIdOrderById(id)) total = total.add(plan.planned);
            if (total.compareTo(trip.budget) > 0)
                throw Problem.invalid("budget","Lower your category allocations first.");
        }
        log.info("Saved trip id={}",trip.id);
        return view(trip);
    }

    @Transactional
    public void delete(Principal p, long id) {
        Trip trip = lock(p,id);
        // Remove member references first. MySQL cascades shares and the remaining trip children.
        settlements.clearTrip(id);
        expenses.clearTrip(id);
        trips.delete(trip);
        log.info("Deleted trip id={}",id);
    }
}
