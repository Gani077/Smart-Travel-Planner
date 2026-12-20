# Review evidence

This evidence comes from isolated Linux runs using Java 21, MySQL Community 8.4.7 and Chromium. Windows commands are provided for use on a laptop. The Windows launcher itself has not been tested on Windows.

## Hosted checks

The Render Docker build reported Spring Boot 3.5.16 on Java 21. HTTPS GET /api/health returned 200 with status UP. The Postman collection against the isolated TiDB staging schema passed all 35 assertions across 25 requests. Production uses a separate schema with eight tables and eleven foreign keys. The protected Vercel preview assets were retrieved using the authenticated CLI and tested in Chromium against the live API. The production JavaScript bundle matched the preview byte for byte. A trip created through the preview was visible after signing in at both the Render and public Vercel URLs. The test trip was removed. The Goa demo and chart loaded on both domains. The original Vercel /api/planner endpoint returned 404.

## Local checks

| Check | Result |
| --- | --- |
| Maven Wrapper clean verify | [14 passed, zero skipped](verification/maven.txt). Five calculation tests and nine HTTP/MySQL tests. |
| React | Clean npm installation, 7 Vitest tests passed, Vite production build passed |
| Spring Boot | [Startup and Java financial writes](verification/spring.txt). Local GET /api/health returned 200 and `{"status":"UP"}`. |
| Browser | [Actual API requests and independent SQL totals](verification/browser.txt). Created a trip, refreshed, signed in again, edited the itinerary, allocated budgets, added and changed expenses, recorded two payments, filtered, edited and deleted the test trip. |
| Storage | [Eight InnoDB tables and eleven foreign keys](verification/mysql.txt). The new trip initially had zero bills. Four bills produced ₹8,000 in expenses and an equal sum of shares, unchanged after settlement. |
| Postman via Newman | [25 requests and 35 assertions passed](verification/postman.txt). |
| Security | Wrong password, malformed JWT, expired JWT, cross-account trip and cross-trip child references rejected. Local CORS preflight 200 from localhost:5173 and 403 from example.invalid. |
| Shutdown | With Spring stopped and Vite running, My trips and Try the Goa demo both displayed the server error. Restarting Spring restored the browser flow. |
| Docker | The cloud builder could not download Maven directly. With a local Maven cache mounted into the build step and offline Maven mode, the container started on PORT=8091 against MySQL and returned UP. The later offline launcher and static path changes were verified using the final executable JAR. |
| Visual comparison | [12 exact matches](verification/pixels.txt) between the previous site and the local Java edition. Chromium at 375×812 and 1366×845, full pages, animations disabled. This covers the captured states only. |

[Before](verification/before) and [after](verification/after) include sign-in, registration, dashboard, new trip, plan and expenses. Open the matching PNGs side by side.

## Explain the calculation

Follow [the integration test](../backend/src/test/java/in/travel/planner/PlannerIntegrationTest.java) from goaExampleAndRetry. Four people share ₹4,000 + ₹2,000 + ₹1,500 + ₹500. A ₹10,000 budget leaves ₹2,000, with 80% used. Shares are ₹2,000 each. Ganesh receives ₹2,000, A is even, B owes ₹500 and C owes ₹1,500. Record both transfers. All four nets become zero while spending remains ₹8,000.

[MoneyTest](../backend/src/test/java/in/travel/planner/MoneyTest.java) checks ₹100 split as ₹33.34, ₹33.33 and ₹33.33. Other integration tests exercise a payer outside a selected pair, editing and deletion after payment, overspending, input rejection, isolation, retrying the same bill ID and concurrent repayment confirmations.
