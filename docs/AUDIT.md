# Architecture audit

The deployed React/Vite UI used Axios to call one Node.js Vercel Function at /api/planner. It stored an account per private Blob document and ran the Goa example in browser memory. The workspace also contained a separate Java project. There was no local Git metadata or Vercel-linked repository. A source checkpoint was saved before edits. No Express server, Next.js API, Firebase, Supabase, localStorage or sessionStorage database was found.

| Operation | Previous implementation | Java edition |
| --- | --- | --- |
| Register and sign in | Node, BCrypt, signed token, Blob | AuthController → AuthService → UserRepository |
| Refresh and sign out | In-memory token cleared | Same client behavior. Saved records load from MySQL after login. |
| Create or edit trips | Node changes the account document | TripController → TripService → JPA |
| Members, itinerary, categories | Node edits the trip | PlanController → PlanService → JPA |
| Actual spending, remaining and usage | JavaScript sums paise | PlanService calculates with BigDecimal |
| Expenses, shares, balances and repayments | Node calculates and stores arrays | FinanceController → FinanceService → Money and relational rows |
| Dashboard, detail and demo | Node responses or in-memory sample | DashboardController, SnapshotService, TripService and DemoService |

## Source map

- backend/src/main/java/in/travel/planner contains the existing controllers, services, DTO records, entities, Spring Security and Spring Data interfaces. Added AccountImport, DemoService, DashboardController and SnapshotService. Replaced the fixed demo seed with per-session Java demo data. Updated AuthService, User, UserRepository, SecurityConfig, TripService, PlanService, FinanceController, FinanceService and Expense.
- backend/src/main/resources contains schema.sql and profile-specific configuration for production, offline and import. Added a separate SQL upgrade for older installations. Updated Dockerfile, its context filter and integration tests.
- frontend/src retains the live React layout, images and CSS. Updated Auth, Trips, Detail, Expenses, main and the central Axios client. Updated Vite proxy and build variable checks. The pending allocation preview is visual feedback. Java validates all saved values.
- Root files include the Windows launcher, Postman collection, documentation, Git exclusions and setup examples. See README for endpoints and relationships.
- The legacy vercel/api/planner.js, lib/accounts.js, lib/store.js, src/demo.js and src/planner.js are excluded from this edition. The legacy deployment remains intact for rollback. No static build can silently fall back to a different backend.
