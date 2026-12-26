# Smart Travel Planner and Budget Management System

**[Open Smart Travel Planner](https://smart-travel-planner-sigma-murex.vercel.app/)** · [Render app](https://smart-travel-ganesh.onrender.com/) · [API health](https://smart-travel-ganesh.onrender.com/api/health)

The Vercel frontend calls the Java 21 Spring Boot API on Render Free. Render also serves the same React application directly. Both links share the same TiDB Cloud Starter database. TiDB is MySQL-compatible. Local development uses MySQL 8.4. The first request after 15 minutes idle can take a minute or more.

One organiser plans a trip and records INR bills for named travellers. Each bill keeps its own participants. The app tracks the itinerary, compares five category budgets with actual spending, splits expenses and suggests repayments. The organiser can record a completed payment made elsewhere. The app never moves money.

**Start here** · [Review and demo](PROJECT_REVIEW.md) · [Interview practice](INTERVIEW_PREP.md) · [MySQL DDL](backend/src/main/resources/schema.sql) · [Postman collection](Travel.postman_collection.json)

## Quick start for the review

This edition runs **React → Java 21 / Spring Boot → MySQL 8.4**. Your local MySQL records are independent of the hosted database.

1. Download the **offline ZIP** from [Releases](https://github.com/svs-ganesh/Smart-Travel-Planner/releases) and extract the whole folder. You need Java 21 on PATH and MySQL 8.4 running on localhost port 3306.
2. In MySQL Workbench, run the one-time SQL below. Choose a password for the new planner database user. Leave student_management alone.
3. Double-click **start-windows.cmd** in the extracted folder. Enter the planner database password when requested. Keep the terminal open. After "Started PlannerApplication" open http://127.0.0.1:8080 and select **Try the Goa demo**. Stop with Ctrl+C.
4. For a permanent trip, exit the demo and create a local account. After refreshing, sign in again to see saved trips. The offline package contains no user data.

The GitHub source archive uses the development instructions below. The offline release adds the compiled JAR and web assets. To recreate it, build both projects, copy backend/target/planner-1.0.0.jar to offline/planner.jar and copy frontend/dist into offline/web. Build with VITE_API_BASE_URL and VITE_API_URL unset so requests use /api.

## Run from source on Windows

Use JDK 21 (including `javac`), MySQL Community Server 8.4, Node.js 24 LTS with npm and VS Code. Install the Java Extension Pack if you want Java navigation. Open the extracted folder containing this README in VS Code. Use PowerShell in the integrated terminal. The first build downloads Maven 3.9.11 and dependencies. No global Maven installation is needed.

```powershell
java -version
javac -version
node -v
npm.cmd -v
mysql --version
mysql -u root -p
```

In the MySQL prompt create **new, empty** databases and a local user. Replace the password placeholder privately. If these names already exist, check ownership before using them. Use only a dedicated test schema for integration tests.

```sql
CREATE DATABASE travel_planner CHARACTER SET utf8mb4;
CREATE DATABASE travel_test CHARACTER SET utf8mb4;
CREATE USER 'planner'@'localhost' IDENTIFIED BY '<your-unique-local-password>';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, REFERENCES, INDEX ON travel_planner.* TO 'planner'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, REFERENCES, INDEX ON travel_test.* TO 'planner'@'localhost';
EXIT;
```

In terminal 1, run from the extracted folder. Environment variables last for this terminal. For local use you can generate a fresh signing key on every start. Changing the key invalidates existing tokens.

```powershell
cd backend
$env:SPRING_DATASOURCE_URL = 'jdbc:mysql://localhost:3306/travel_planner'
$env:SPRING_DATASOURCE_USERNAME = 'planner'
$env:SPRING_DATASOURCE_PASSWORD = (Get-Credential -UserName planner -Message 'Local MySQL password').GetNetworkCredential().Password
$env:JWT_SECRET = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
$env:FRONTEND_URL = 'http://localhost:5173'
.\mvnw.cmd spring-boot:run
```

Spring Boot 3.5.16 serves the API at `http://localhost:8080/api`. It runs the eight `CREATE TABLE IF NOT EXISTS` statements and Hibernate validates the mappings. It never drops or resets tables. Use a migration for an existing incompatible schema. The app reads environment variables directly. Keep credentials and tokens out of source, issues and screenshots.

In terminal 2, from the extracted folder, run the following.

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

Open http://localhost:5173 and select **Create account**. Use a name, an email and a password of at least eight characters (at most 72 UTF-8 bytes). Create a trip, then open **View trip**. Vite proxies `/api` to port 8080. Hash routes work on static hosts.

### Goa demo

Click **Try the Goa demo**. Spring creates a separate temporary owner with a ₹10,000 trip and ₹8,000 spent. Exit discards the browser session. A scheduled Java task cleans up expired demo accounts after 31 minutes, in batches every five minutes while running. Private accounts have no demo expiry. The demo requires Spring and MySQL.

## Verification

Keep terminal 1's DB credentials and signing key. Run in `backend` with the demo profile off. Tests create unique fixture accounts and may leave records in the test database. The test server uses a random port.

```powershell
$env:TEST_DB_URL = 'jdbc:mysql://localhost:3306/travel_test'
.\mvnw.cmd clean package
```

Without a matching `TEST_DB_URL` ending in `/travel_test`, the nine MySQL tests are skipped. Check the skipped count. Changes to a real database are unnecessary. In `frontend` run `npm.cmd test` and `npm.cmd run build`. The production output is `dist`.

For a black-box walkthrough, import `Travel.postman_collection.json` into Postman and run the entire collection in order with Collection Runner on a **local development server**. It generates credentials in runtime variables, saves and retries a payment, checks totals and deletes just its own trip. The test user remains. Alternatively run `npx.cmd --yes newman@6 run Travel.postman_collection.json` from the project root with the server running.

Verified in Linux with Java 21, MySQL 8.4.7, Node 24 and Chromium. The Maven build passed 5 calculation tests and 9 HTTP/MySQL tests with no skips. Vitest passed 7 form tests. The Vite production build succeeded. Newman passed 35 assertions across 25 requests. The local UI walkthrough used 375 px and 1366 px viewports. Windows commands and external hosting are setup guidance.

## Database and code

[Full SQL](backend/src/main/resources/schema.sql) defines all columns, indexes, checks and foreign keys. This diagram shows the stored relationships. Financial totals are calculated on demand.

```mermaid
erDiagram
  users ||--o{ trips : owns
  trips ||--|{ trip_members : includes
  trips ||--o{ itineraries : schedules
  trips ||--|{ budget_categories : allocates
  trips ||--o{ expenses : records
  trip_members ||--o{ expenses : pays
  expenses ||--|{ expense_shares : divides
  trip_members ||--o{ expense_shares : owes
  trips ||--o{ settlements : records
  trip_members ||--o{ settlements : sends
  trip_members ||--o{ settlements : receives
  users {
    bigint id PK
    varchar email UK
    varchar name
    varchar password_hash
  }
  trips {
    bigint id PK
    bigint owner_id FK
    date start_date
    date end_date
    decimal budget
  }
  trip_members {
    bigint id PK
    bigint trip_id FK
    varchar name
    boolean organiser
  }
  itineraries {
    bigint id PK
    bigint trip_id FK
    date activity_date
    time activity_time
    decimal estimate
    boolean done
  }
  budget_categories {
    bigint id PK
    bigint trip_id FK
    varchar category
    decimal planned
  }
  expenses {
    bigint id PK
    bigint trip_id FK
    bigint payer_id FK
    decimal amount
    varchar category
    date expense_date
  }
  expense_shares {
    bigint id PK
    bigint expense_id FK
    bigint member_id FK
    decimal amount
  }
  settlements {
    bigint id PK
    bigint trip_id FK
    bigint sender_id FK
    bigint receiver_id FK
    decimal amount
    varchar confirmation_id
    datetime confirmed_at
  }
```

Member names and category names are unique per trip. Each member appears at most once per bill. A confirmation UUID is unique within a trip. The service checks that member IDs belong to the trip. Trip deletion first removes settlements and expenses, then deletes the trip. InnoDB cascades shares and the remaining children in that transaction.

Start with `backend/src/main/java/in/travel/planner/`. Controllers accept validated records. Services enforce ownership and business rules. Repositories use Spring Data JPA. `Money.split` sorts participant IDs and divides integer paise. `FinanceService.calculate` computes paid minus share plus sent minus received. `Money.suggest` matches debtors and creditors by ID. Each match clears at least one side. This does not guarantee the fewest transfers.

## API

Paths below start at `/api`. For protected requests send `Authorization: Bearer <token>`. Use JSON with ISO dates and 24-hour times. Write amounts as decimal strings with up to ten integer digits and two decimal places. A trip may last one day. Status uses inclusive dates in Asia/Kolkata.

| Route | Methods and purpose |
| --- | --- |
| `/auth/register`, `/auth/login` | POST a name, email and password to register. Omit name for login. Both return name, token and expiresAt in epoch milliseconds. |
| `/health` | GET public process health |
| `/auth/demo` | POST creates an isolated demo session and returns its trip ID |
| `/dashboard` | GET owned trips with the upcoming count |
| `/trips/{id}/snapshot` | GET all trip panels in a read-only transaction |
| `/trips` | GET owned trips, POST a trip |
| `/trips/{id}` | GET, PUT or DELETE one owned trip |
| `/trips/{id}/members` | GET, POST. Append `/{memberId}` for PUT or DELETE |
| `/trips/{id}/itinerary` | GET, POST. Append `/{activityId}` for PUT or DELETE |
| `/trips/{id}/budgets` | GET summary or PUT all five allocations |
| `/trips/{id}/expenses` | GET with optional `?category=Food`, POST. Append `/{expenseId}` for PUT or DELETE |
| `/trips/{id}/balances` | GET member totals and suggested repayments |
| `/trips/{id}/settlements` | GET history, POST a confirmed real-world payment |

POST `/trips` with the following body. The 201 response includes these fields, a generated `id` and a derived `status`. The organiser is added automatically.

```json
{"title":"Goa","origin":"Pune","destination":"Goa","startDate":"2027-01-10","endDate":"2027-01-12","budget":"10000.00","notes":null}
```

For example, if trip 7 contains members 1, 2 and 3, POST `/trips/7/expenses` with the following request.

```json
{"title":"Lunch","amount":"600.00","category":"Food","date":"2027-01-11","payerId":1,"participantIds":[2,3],"note":null}
```

Example 201 response with an excluded payer.

```json
{"id":9,"title":"Lunch","category":"Food","amount":600.00,"date":"2027-01-11","payerId":1,"shares":{"2":300.00,"3":300.00},"note":null}
```

GET `/trips/7/balances` then returns the following if this is the only bill.

```json
{"members":[{"memberId":1,"paid":600,"share":0,"net":600},{"memberId":2,"paid":0,"share":300,"net":-300},{"memberId":3,"paid":0,"share":300,"net":-300}],"suggestions":[{"senderId":2,"receiverId":1,"amount":300},{"senderId":3,"receiverId":1,"amount":300}]}
```

After member 2 actually pays member 1, POST `/trips/7/settlements`.

```json
{"senderId":2,"receiverId":1,"amount":"300.00","confirmationId":"fd067e8e-28c3-49e4-9096-d8a6c5b2b2cc"}
```

The 200 receipt adds `id` and UTC `confirmedAt`. Use one fresh UUID for each payment and reuse it when retrying the same confirmation. Add a submissionId UUID for each new expense. The UI keeps this ID across retries and a duplicate returns 409. Financial writes lock the owned trip. A matching retry returns its existing receipt. New submissions must match a current suggestion exactly. Stale, excessive and changed retries return 409. Edits replace shares, deletions cascade shares and both preserve past payments. For a failed request inspect `message` and `fields`, for example `{"message":"Record not found.","fields":{}}`. Expect 400 for invalid forms, 401 for missing or expired credentials and 404 for absent or foreign records.

JWTs use HS256 and expire after 30 minutes. React keeps the bearer token in memory, clears it on logout or expiry and requires sign-in after refresh. Signing out does not revoke previously copied tokens. Spring checks the signed subject, issuer and expiry. BCrypt stores password hashes. CORS allows configured origins only. Use HTTPS beyond localhost.

See [test evidence](docs/VERIFICATION.md) and [the project audit](docs/AUDIT.md).

## Troubleshooting

- If `javac` or `mysql` is missing, add the JDK 21 and MySQL Server 8.4 `bin` directories to PATH. Open a fresh terminal and check `JAVA_HOME`.
- For access denied, try `mysql -u planner -p travel_planner`. Confirm MySQL is started and the environment variables are set in the backend terminal.
- If registration fails in the browser, check Spring on 8080 and Vite on 5173. Use the exact allowed origin, including protocol and port. Update the Vite proxy if you change the local API port.
- A 409 on a name may mean it is already used on this trip. Use distinct display names. For stale payments reopen the trip and check the latest balances first.
- If a package download fails, check your network or proxy. Do not turn off TLS verification.

## Hosting and migration

See [deployment, data checks and rollback](docs/DEPLOYMENT.md).

Login photography from Unsplash · [Goa](https://images.unsplash.com/photo-1512343879784-a960bf40e7f2) · [Manarola](https://images.unsplash.com/photo-1516483638261-f4dbaf036963) · [Moraine Lake](https://images.unsplash.com/photo-1493246507139-91e8fad9978e). Fonts are bundled through Fontsource.
