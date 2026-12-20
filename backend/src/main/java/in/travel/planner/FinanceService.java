package in.travel.planner;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.slf4j.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import in.travel.planner.FinanceController.*;

@Service
@Transactional(readOnly = true)
class FinanceService {
    private static final Logger log = LoggerFactory.getLogger(FinanceService.class);
    private final TripService trips;
    private final MemberRepository members;
    private final ExpenseRepository expenses;
    private final ShareRepository shares;
    private final SettlementRepository settlements;

    FinanceService(TripService trips, MemberRepository members, ExpenseRepository expenses,
                   ShareRepository shares, SettlementRepository settlements) {
        this.trips = trips;
        this.members = members;
        this.expenses = expenses;
        this.shares = shares;
        this.settlements = settlements;
    }

    private BillView view(Expense bill, Map<Long,BigDecimal> split) {
        return new BillView(bill.id,bill.title,bill.category,bill.amount,bill.expenseDate,bill.payerId,split,bill.note);
    }

    private void checkCategory(String category) {
        if (!TripService.CATEGORIES.contains(category)) throw Problem.invalid("category","Choose a listed category.");
    }

    public List<BillView> expenses(Principal p, long tripId, String category) {
        trips.owned(p,tripId);
        if (category != null) checkCategory(category);
        var byBill = new HashMap<Long,Map<Long,BigDecimal>>();
        for (var s : shares.forTrip(tripId))
            byBill.computeIfAbsent(s.expenseId,k -> new LinkedHashMap<>()).put(s.memberId,s.amount);
        var result = new ArrayList<BillView>();
        for (var bill : expenses.findByTripIdOrderByExpenseDateDescIdDesc(tripId)) {
            if (category == null || category.equals(bill.category)) result.add(view(bill,byBill.get(bill.id)));
        }
        return result;
    }

    @Transactional
    public BillView saveExpense(Principal p, long tripId, Long id, BillForm form) {
        var trip = trips.lock(p,tripId);
        var bill = id == null ? new Expense() : expenses.findByIdAndTripId(id,tripId).orElseThrow(Problem::missing);
        TripService.checkDate(trip,form.date());
        checkCategory(form.category());
        var ids = new HashSet<Long>();
        for (var member : members.findByTripIdOrderById(tripId)) ids.add(member.id);
        if (!ids.contains(form.payerId()) || !ids.containsAll(form.participantIds())) throw Problem.missing();
        var split = Money.split(form.amount(),form.participantIds());

        // A retry of the same form must never charge the group twice.
        if (id == null && form.submissionId() != null)
            bill.submissionId = form.submissionId().toString();
        bill.tripId = tripId;
        bill.title = form.title().strip();
        bill.category = form.category();
        bill.amount = form.amount();
        bill.expenseDate = form.date();
        bill.payerId = form.payerId();
        bill.note = form.note();
        expenses.save(bill);
        if (id != null) shares.clearExpense(id);
        for (var entry : split.entrySet()) {
            var share = new Share();
            share.memberId = entry.getKey();
            share.amount = entry.getValue();
            share.expenseId = bill.id;
            shares.save(share);
        }
        log.info("Saved expense trip={} id={}",tripId,bill.id);
        return view(bill,split);
    }

    @Transactional
    public void deleteExpense(Principal p, long tripId, long id) {
        trips.lock(p,tripId);
        var bill = expenses.findByIdAndTripId(id,tripId).orElseThrow(Problem::missing);
        expenses.delete(bill);
        log.info("Deleted expense trip={} id={}",tripId,id);
    }

    public Ledger balances(Principal p, long tripId) {
        trips.owned(p,tripId);
        return calculate(tripId);
    }

    private Ledger calculate(long tripId) {
        var paid = new HashMap<Long,BigDecimal>();
        var owed = new HashMap<Long,BigDecimal>();
        var net = new TreeMap<Long,BigDecimal>();
        for (var bill : expenses.findByTripIdOrderByExpenseDateDescIdDesc(tripId))
            paid.merge(bill.payerId,bill.amount,BigDecimal::add);
        for (var s : shares.forTrip(tripId)) owed.merge(s.memberId,s.amount,BigDecimal::add);
        for (var m : members.findByTripIdOrderById(tripId)) {
            paid.putIfAbsent(m.id,BigDecimal.ZERO);
            owed.putIfAbsent(m.id,BigDecimal.ZERO);
            net.put(m.id,paid.get(m.id).subtract(owed.get(m.id)));
        }
        for (var r : settlements.findByTripIdOrderByIdDesc(tripId)) {
            net.put(r.senderId,net.get(r.senderId).add(r.amount));
            net.put(r.receiverId,net.get(r.receiverId).subtract(r.amount));
        }
        var rows = new ArrayList<Balance>();
        for (long id : net.keySet()) rows.add(new Balance(id,paid.get(id),owed.get(id),net.get(id)));
        return new Ledger(rows,Money.suggest(net));
    }

    private Receipt receipt(Settlement r) {
        return new Receipt(r.id,r.senderId,r.receiverId,r.amount,r.confirmedAt.toInstant(ZoneOffset.UTC),r.confirmationId);
    }

    public List<Receipt> history(Principal p, long tripId) {
        trips.owned(p,tripId);
        return settlements.findByTripIdOrderByIdDesc(tripId).stream().map(this::receipt).toList();
    }

    @Transactional
    public Receipt confirm(Principal p, long tripId, Payment request) {
        // All writes acquire this same trip lock before reading balances.
        trips.lock(p,tripId);
        var key = request.confirmationId().toString();
        var previous = settlements.findByTripIdAndConfirmationId(tripId,key);
        if (previous.isPresent()) {
            var prior = previous.get();
            if (prior.senderId.equals(request.senderId()) && prior.receiverId.equals(request.receiverId())
                    && prior.amount.compareTo(request.amount())==0) return receipt(prior);
            throw Problem.conflict("That confirmation ID belongs to a different payment.");
        }
        if (members.findByIdAndTripId(request.senderId(),tripId).isEmpty()
                || members.findByIdAndTripId(request.receiverId(),tripId).isEmpty()) throw Problem.missing();
        var suggestions = calculate(tripId).suggestions();
        boolean current = suggestions.stream().anyMatch(t -> t.senderId()==request.senderId()
            && t.receiverId()==request.receiverId() && t.amount().compareTo(request.amount())==0);
        if (!current) throw Problem.conflict("Balances changed. Reopen the trip to check the current suggestion.");
        var record = new Settlement();
        record.tripId = tripId;
        record.senderId = request.senderId();
        record.receiverId = request.receiverId();
        record.amount = request.amount().setScale(2);
        record.confirmationId = key;
        record.confirmedAt = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
        settlements.save(record);
        log.info("Recorded repayment trip={} id={}",tripId,record.id);
        return receipt(record);
    }
}
