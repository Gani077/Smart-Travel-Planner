# Technical interview practice

## Smart Travel Planner and Budget Management System

Start with three methods. Open `Money.split` for a single bill, `FinanceService.saveExpense` for the database transaction and `FinanceService.calculate` for the group result. Java sources are in `backend/src/main/java/in/travel/planner/`.

### Twenty project questions

**1. What problem does this solve?**  
A trip estimate, a real bill and a repayment mean different things. The app keeps them separate. Only bills increase spending. Each bill says who paid and who participated.

**2. Why store shares for every expense?**  
If Ganesh buys lunch for A and B, C should owe nothing. Adding a friend later must leave this lunch alone. A share row stores the actual portion assigned at the time of that bill.

**3. Where is object-oriented programming visible?**  
An `Expense` entity represents a persistent bill. A `BillForm` record describes incoming data. `FinanceService` owns operations on the bill, while `Money` handles arithmetic. The service receives repositories through its constructor. Spring supplies objects implementing the repository interfaces.

**4. Why use BigDecimal?**  
Binary floating point can approximate decimal amounts. The server accepts decimal values, validates the number of places and stores DECIMAL values. `compareTo` checks numeric equality across different scales. `equals` also checks scale.

**5. Which Java collections do you use?**  
A List receives participant IDs. A HashSet checks which members belong to the trip. A TreeSet sorts the selected IDs and lets us detect duplicates by size. A LinkedHashMap keeps shares in insertion order. A TreeMap processes balances in member ID order.

**6. How do you avoid losing one paisa?**  
Move the decimal two places right and use `longValueExact`. Divide by participant count. The remainder tells us how many people get one additional paisa. The maximum bill is ₹9,999,999,999.99, which fits safely in a long after conversion.

**7. What is the time complexity?**  
For k participants, sorting through a TreeSet costs O(k log k), then distributing shares costs O(k). The split needs O(k) space. For n members with net totals already computed, sorting and building suggestions costs O(n log n) and the two-pointer walk costs O(n). Reading all bills, shares and settlements also takes time proportional to their counts. TreeMap updates cost O(log n).

**8. How do you calculate the budget?**  
Sum expense amounts once. Subtract that total from the trip budget. Multiply spent by 100 and divide by the budget for the percentage. The API rounds the displayed percentage to two decimals. It checks exact spent against budget for the warning.

**9. What is the net formula?**  
Paid − assigned share + repayments sent − repayments received. Sending ₹500 increases a debtor's net by ₹500. The receiver's net drops by the same amount. All nets must sum to zero.

**10. Why is the transfer count not necessarily minimal?**  
The algorithm walks IDs in order. It never compares all possible matches. For debts 4 and 6 and credits 6 and 4 in that order, it suggests 4, 2 and 4. Matching equal amounts would use two transfers.

**11. How do the tables relate?**  
One user owns many trips. Each trip contains members. One member can pay many expenses. Expenses and members have a many-to-many participation relationship via `expense_shares`. The link stores the amount owed. One settlement references a sender and a receiver.

**12. How would you list the category totals in SQL?**  
Join expenses to the owned trip. Bind the two parameters, using the authenticated owner. Joining shares before summing the bill would count a four-person bill four times.

```sql
SELECT e.category, SUM(e.amount) AS spent
FROM expenses e JOIN trips t ON t.id = e.trip_id
WHERE t.id = ? AND t.owner_id = ?
GROUP BY e.category
ORDER BY spent DESC;
```

**13. What do the Spring annotations do?**  
`@RestController` exposes JSON routes. `@RequestBody` binds JSON. `@Valid` runs Jakarta validation. `@Service` registers business logic. `@Transactional` groups related database writes. `@RestControllerAdvice` provides common error responses.

**14. What does JPA handle?**  
JPA defines entity persistence. Hibernate implements it. Spring Data creates repository implementations and derives queries from names such as `findByIdAndTripId`. During a transaction, Hibernate detects changes to managed entities and flushes them at commit. SQL foreign keys enforce references.

**15. What happens if an expense edit fails halfway?**  
The service validates the new split, saves the bill, removes old shares and inserts replacements in one transaction. A runtime failure rolls back the changes. Confirmed settlements remain separate. Removing a bill cascades its share rows through MySQL.

**16. How do authentication and authorisation differ here?**  
BCrypt checks a password against a stored hash. Spring issues and verifies a signed JWT containing subject and expiry. A valid signature identifies the account. The owner query determines whether that account may use the requested trip. A child ID must also belong to that trip.

**17. Why keep the token in memory?**  
The token disappears on reload. Users have to sign in again. Sign-out clears the client and expiry is enforced by Spring. A copied valid token can still work until it expires. There is no server revocation list. Avoid logging it or storing it in source.

**18. How do you prevent double repayment?**  
The form creates a confirmation UUID when opened. A retry from the same form keeps that UUID. The service locks the trip, looks up the UUID and checks the payment details. It returns the saved receipt for an identical retry. For a new key it recomputes current suggestions before saving. A unique database constraint protects the pair of trip and UUID.

**19. How does React update the screen?**  
Controlled inputs read and update state. The form calls `write` in `Detail.jsx`. After the API succeeds, a revision change makes `useEffect` fetch fresh data. A category filter changes the visible bills, leaving totals calculated from the entire trip.

**20. How would you deploy it?**  
React on Vercel sends HTTPS requests to Java 21 Spring Boot in Docker on Render. Spring Data JPA and Hibernate access TiDB Cloud Starter through MySQL Connector/J with TLS. TiDB is MySQL-compatible. For local development I use native MySQL 8.4. The Render service can sleep after 15 idle minutes.

### Trace one request

1. In `frontend/src/Expenses.jsx` select Ganesh as payer and only A and B as participants. Enter ₹600 for Food. `ExpenseForm.save` sends a numeric payer ID and an array of participant IDs.
2. `Detail.jsx` calls `api.post` through `frontend/src/api.js`. Axios sends JSON to `/api/trips/{tripId}/expenses` with a bearer header.
3. Spring Security verifies the JWT. `FinanceController.add` accepts a validated `BillForm`. `FinanceService.saveExpense` locks the owned trip and checks dates, category and all IDs.
4. `Money.split` yields two shares of ₹300. `ExpenseRepository.save` inserts the expense. `ShareRepository.save` runs for each participant. The transaction commits.
5. The API returns 201 and a `BillView` with a map of shares. React refreshes the bill list, budget and balances. Ganesh receives ₹600. A and B each owe ₹300.

### Dry runs for the whiteboard

**Equal split.** Input IDs [12, 4, 9] become [4, 9, 12]. ₹100 gives 10,000 paise. The quotient is 3,333 and the remainder is 1.

| ID | Base paise | Extra | Final amount |
| --- | ---: | ---: | ---: |
| 4 | 3,333 | 1 | ₹33.34 |
| 9 | 3,333 | 0 | ₹33.33 |
| 12 | 3,333 | 0 | ₹33.33 |

Repeat with ₹0.01. The quotient is zero, so the shares are ₹0.01, ₹0 and ₹0. Every selected member still has a row.

**Suggestions.** Ganesh has +₹2,000, A has ₹0, B has −₹500 and C has −₹1,500. Skip A. Match B with Ganesh for the smaller amount, ₹500. Advance B because his working debt is cleared. Ganesh has ₹1,500 credit left. Match C for ₹1,500. Both working values reach zero. Only recorded payments affect the stored history and the next calculation.

### Evidence to reproduce

Run the commands in [README](README.md#verification). `MoneyTest` covers the remainder, one paisa, maximum amount, invalid values and multiple creditors. `PlannerIntegrationTest` covers the four-person example, edits after payment, solo overspending, plan validation, rejected bills, owner isolation, expired tokens and a race between two confirmations. The verified run passed 12 backend tests, 5 React tests and 33 Newman assertions.

### Three live coding exercises

1. **Warn at 90%.** Add a near-limit flag in `PlanService.summary` and `BudgetView`. Compare `spent × 100` with `budget × 90` using BigDecimal. Test 89.99%, 90%, 100% and over 100%. Give overspending priority.
2. **Add a payer filter.** Extend `Expenses.jsx` next to the category filter. Convert select values to numeric IDs. Test both filters together and confirm the metrics remain unchanged.
3. **Change a lunch split.** Extend `subsetLateJoinEditAndDeletePreserveRepayments` with a second edit that leaves only B participating. Check B owes ₹450, A's old share disappeared and the confirmed ₹300 transfer remains.

### Ten-minute mock interview

- **0–2 min** · Explain who uses the app. Give the lunch example before naming any framework.
- **2–5 min** · Trace the request. Show the owner check, validation failure, insert and two shares.
- **5–8 min** · Dry-run both algorithms. Explain why editing a bill after payment can create a credit.
- **8–10 min** · Show a test and describe a limitation. If asked about assistance, identify the generated code you used, what you personally checked and any change you actually made. Do not invent contributions or debugging stories.
