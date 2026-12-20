package in.travel.planner;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.security.Principal;
import java.util.*;
import org.springframework.scheduling.annotation.*;


import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import in.travel.planner.TripController.TripForm;
import in.travel.planner.PlanController.*;
import in.travel.planner.FinanceController.BillForm;

@Service
@org.springframework.context.annotation.Profile("!import")
@EnableScheduling
class DemoService {
    private final AuthService auth;
    private final UserRepository users;
    private final TripService trips;
    private final PlanService plan;
    private final FinanceService finance;

    DemoService(AuthService auth, UserRepository users, TripService trips, PlanService plan, FinanceService finance) {
        this.auth = auth;
        this.users = users;
        this.trips = trips;
        this.plan = plan;
        this.finance = finance;
    }

    record Demo(AuthController.Session session, long tripId) {}

    @Transactional
    public Demo start() {
        // A private temporary owner keeps demo writes isolated from every other session.
        var owner = new User();
        owner.name = "Ganesh";
        owner.email = "demo:" + UUID.randomUUID();
        owner.passwordHash = "disabled";
        owner.demoUntil = java.time.LocalDateTime.now(java.time.ZoneOffset.UTC).plusMinutes(31);
        users.save(owner);
        Principal p = () -> owner.id.toString();
        var start = LocalDate.now(TripService.INDIA).plusDays(7);
        long id = trips.save(p,null,new TripForm("Goa getaway","Pune","Goa",start,start.plusDays(2),
            BigDecimal.valueOf(10000),null)).id();
        for (String name : List.of("A","B","C")) plan.saveMember(p,id,null,new MemberForm(name));
        var ids = plan.members(p,id).stream().map(MemberView::id).toList();
        plan.allocate(p,id,new BudgetForm(Map.of("Stay",BigDecimal.valueOf(4000),"Transport",BigDecimal.valueOf(2000),
            "Food",BigDecimal.valueOf(1500),"Activities",BigDecimal.valueOf(500),"Other",BigDecimal.valueOf(2000))));
        finance.saveExpense(p,id,null,new BillForm("Hotel","Stay",BigDecimal.valueOf(4000),start,ids.get(0),ids,null,null));
        finance.saveExpense(p,id,null,new BillForm("Train","Transport",BigDecimal.valueOf(2000),start,ids.get(1),ids,null,null));
        finance.saveExpense(p,id,null,new BillForm("Lunch","Food",BigDecimal.valueOf(1500),start,ids.get(2),ids,null,null));
        finance.saveExpense(p,id,null,new BillForm("Boat ride","Activities",BigDecimal.valueOf(500),start,ids.get(3),ids,null,null));
        plan.saveActivity(p,id,null,new ActivityForm("Boat ride",start.plusDays(1),java.time.LocalTime.of(9,0),
            "Panjim",BigDecimal.valueOf(500),false));
        return new Demo(auth.issue(owner),id);
    }

    // Only expired demo owners are eligible, even after a server restart.
    @Scheduled(fixedDelay = 300000)
    @Transactional
    public void clearExpired() {
        var now = java.time.LocalDateTime.now(java.time.ZoneOffset.UTC);
        for (var owner : users.findTop20ByDemoUntilBefore(now)) {
            Principal p = () -> owner.id.toString();
            for (var trip : trips.list(p)) trips.delete(p,trip.id());
            users.delete(owner);
        }
    }
}
