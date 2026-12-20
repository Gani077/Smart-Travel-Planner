# Project review

## Smart Travel Planner and Budget Management System

**Opening question** · Four friends have spent ₹8,000. If one paid ₹4,000 and another paid ₹500, who still owes money? And what happens if a fifth friend joins tomorrow?

### Problem and objectives

Chat messages record promises and last-minute changes. A spreadsheet often contains a mix of estimates, bills and transfers. Treating all of them as spending inflates the total. Dividing by today's group size changes the cost of yesterday's lunch.

The application gives one organiser a day-wise plan, per-category allocations and a record of each bill's actual participants. The goals are to conserve every paisa, protect trips between accounts, preserve real repayment history and explain each result from stored rows. Travellers can participate without creating accounts. All amounts are INR.

### Two-minute explanation

A group planning a holiday needs answers to three questions. What are we doing today? How much have we spent? Who owes whom?

Consider a Goa trip with four friends and a ₹10,000 budget. The organiser can add travellers, schedule a boat ride and set aside money for transport, accommodation, food and activities. An estimate tells us what we might pay. A real bill changes spending. If the ride is estimated at ₹500 and the operator charges ₹450, only ₹450 enters the spending total.

Each expense stores the payer and a list of people who took part. If Ganesh pays ₹600 for A and B, the app assigns ₹300 to A and ₹300 to B. Later arrivals have no share in that bill. If a bill cannot divide evenly, the server assigns the extra paise to the lowest selected IDs. This keeps the sum exact and predictable.

For the demo, all four share ₹8,000. Each person's share is ₹2,000. Ganesh paid ₹4,000, so he should receive ₹2,000. B owes ₹500 and C owes ₹1,500. Once they pay Ganesh outside the application, the organiser records the payments. Everyone's balance becomes zero and the trip still costs ₹8,000.

React collects the details. Spring checks the signed account ID and verifies the trip and travellers. MySQL stores each share. We can follow the final ₹500 bill from the form through the Java calculation to four ₹125 rows. Tests check the arithmetic, a second account's access and what happens when the same payment is submitted twice.

### Five-minute demonstration

Choose Try the Goa demo from the [local application](README.md). The dates are generated from the day you start the demo. Use dates shown on screen. Keep `Money.java` and `PlannerIntegrationTest.java` open in VS Code.

| Time | Action | Observable result |
| --- | --- | --- |
| 0:00–0:45 | Open Goa getaway and select Trip plan. Show Ganesh, A, B and C. | Stay ₹4,000, Transport ₹2,000, Food ₹1,500, Activities ₹500 and Other ₹2,000. Unallocated ₹0. |
| 0:45–1:30 | Edit the existing boat ride estimate and save. | Estimates do not change spending. ₹8,000 is spent and ₹2,000 remains. |
| 1:30–2:30 | Open Expenses & balances. Inspect Boat ride, Activities, ₹500, paid by C with all four selected. Open split details. | Four shares of ₹125. Total ₹8,000, remaining ₹2,000, usage 80%. |
| 2:30–3:30 | Read the table below. Filter by Food and clear the filter. | Only the history list changes. The full trip totals stay in view. |
| 3:30–4:15 | Simulate the completed repayments in the demo. Record B paying Ganesh first. Then record C paying Ganesh. | After B, Ganesh is owed ₹1,500. After C every net is zero. Two history entries, still ₹8,000 spent. |
| 4:15–5:00 | Show the bill and its shares in MySQL. Point to the retry assertion in `goaExampleAndRetry`. | A retry returns the original receipt. Spending comes only from expenses. |

| Traveller | Paid | Share | Net before repayment |
| --- | ---: | ---: | ---: |
| Ganesh | ₹4,000 | ₹2,000 | +₹2,000 |
| A | ₹2,000 | ₹2,000 | ₹0 |
| B | ₹1,500 | ₹2,000 | −₹500 |
| C | ₹500 | ₹2,000 | −₹1,500 |

![Verified desktop example with the final bill and two suggestions](docs/goa.png)

Run this read-only query in your local demo database while the demo is open. Replace 123 with the trip ID shown after #/trips/ in the browser.

```sql
SELECT e.id, m.name, s.amount AS individual_share
FROM users u JOIN trips t ON t.owner_id = u.id
JOIN expenses e ON e.trip_id = t.id
JOIN expense_shares s ON s.expense_id = e.id
JOIN trip_members m ON m.id = s.member_id
WHERE t.id = 123 AND u.demo_until IS NOT NULL
  AND t.title = 'Goa getaway' AND e.title = 'Boat ride'
ORDER BY e.id, m.id;
```

### ER walkthrough and code map

Use the [diagram](README.md#database-and-code) alongside [schema.sql](backend/src/main/resources/schema.sql). A user owns many trips. Each trip has members, itinerary entries, five allocations, expenses and settlements. The payer FK goes directly to a member. The share table connects a bill with its participants and stores each amount. A settlement references two members on the same trip. A repayment can outlive a corrected or deleted bill.

Java file names here are relative to `backend/src/main/java/in/travel/planner/`. The tests use `backend/src/test/java/in/travel/planner/`.

| Evidence for the panel | Code to open | Check or practice change |
| --- | --- | --- |
| Registration and trip creation | `AuthService.register`, `TripService.save`, `frontend/src/Trips.jsx` | Sign out and back in. Try a smaller title limit in the React form and the Java DTO together. |
| Planning | `PlanService.allocate` and `summary`, `frontend/src/Plan.jsx` | Change the estimate and check spent. Practise adding an unallocated percentage. |
| Finance | `frontend/src/Expenses.jsx` → `ExpenseForm.save` → `frontend/src/Detail.jsx` → `write` → `FinanceController.add` → `FinanceService.saveExpense` | Exclude the payer and inspect the share rows. Add another JUnit case for ₹0.02 among three. |
| Repayment | `FinanceService.calculate`, `Money.suggest` and `FinanceService.confirm` | Send the same UUID twice. Practise adding a test for the same UUID with a different amount. |

### Module 24 evidence

The training workbook and slides were unavailable. This maps the review topics in the supplied material to verifiable code.

- **Validation.** `@Valid` on `FinanceController.add` checks the record. `Money.split` rejects duplicate IDs. Send an empty participant array and inspect the 400 field error.
- **Exception handling.** `ApiErrors.handle` and `Problem.missing` return a safe 404. Request another user's trip and a missing trip. Both responses should match.
- **Logging.** The integration run emitted `Saved expense trip=10 id=9`. No note, password or bearer token appears in that event. The advice records rejected status codes and unexpected exception types.
- **Security.** `SecurityConfig.security` verifies bearer tokens. `TripRepository.lockOwned` checks the signed subject against the owner before changes. `FinanceService.saveExpense` checks membership inside the same trip.
- **Code quality.** `MoneyTest.preservesEveryPaisa` exercises 1,000 totals and the maximum amount. `PlannerIntegrationTest.competingPaymentsOnlyRecordOnce` checks simultaneous submissions with distinct IDs.

### Likely panel questions

**What is smart here?** A rule gives every paisa an owner, compares plans with spending and suggests transfers. There is no trained model.

**Can spending exceed the plan?** Yes. Real bills remain valid. An over-budget warning uses the exact amount before percentage rounding. Excessive planned allocations are rejected.

**Why lock a trip?** Two requests may arrive before either has finished. The second waits, reads the new balances and cannot record a cleared suggestion again.

**Why can an edit reverse a debt?** A confirmed repayment happened in the real world. If the bill drops afterwards, the person who already paid can become a creditor.

### Peer review and limits

- [ ] Have a classmate predict who owes what for a ₹600 lunch paid by Ganesh for A and B only.
- [ ] Add C afterwards, edit the bill to ₹450 and verify A and B each owe ₹225.
- [ ] Navigate by keyboard, check the mobile layout and try deleting a referenced member.
- [ ] Note the actual feedback, any change and the retest. Do not claim a review until it happens.

The app uses one organiser, unique display names per trip, equal splits and exact suggested repayments. It loads a trip's bills in memory. It has no payment gateway or shared editing. Large histories would benefit from pagination and aggregate queries. Invitations, audit corrections and explicit partial repayments require permission and data-model design. External hosting remains a plan.
