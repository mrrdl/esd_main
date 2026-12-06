# Student Room Swapping Portal (Academic-ERP, problem 7.2)

A student logs in with Google, asks another student to exchange rooms, and the other student
accepts or rejects on their next login. On accept, the two room allocations are swapped in one
transaction and every other pending request that is now outdated is cancelled (cascade).

**Stack:** Java 17 · Spring Boot 3.3 (Web, Data JPA/Hibernate, Validation, Security, OAuth2 Client) · MySQL 8 ·
plain HTML/CSS/JS single-page front-end served by Spring Boot (same origin, so session cookie + OAuth just work).

---------------------------------------------------------------------------------------------------

## 1. Run it

### 1.1 Database
```bash
mysql -u root -p < db/create_schema.sql
mysql -u root -p < db/alter_schema.sql
# EDIT the e-mail addresses in db/insert_data.sql first (see 1.3), then:
mysql -u root -p < db/insert_data.sql
```

### 1.2 Google OAuth credentials
1. https://console.cloud.google.com -> create/select a project.
2. *APIs & Services -> OAuth consent screen*: User type **External**, fill app name + your e-mail,
   add your test Google accounts under **Test users**.
3. *Credentials -> Create credentials -> OAuth client ID -> Web application*.
   Authorised redirect URI: `http://localhost:8080/login/oauth2/code/google`
4. Copy the client id and secret.

### 1.3 Test accounts (required by the assignment: separate e-mail for Admin and Normal user)
Use **different** Google accounts. In `db/insert_data.sql` replace
`your.admin.account@gmail.com` with the admin Gmail and `student.one@gmail.com`,
`student.two@gmail.com`, ... with student Gmail accounts. Only the e-mails in the `admins` /
`students` tables can log in; any other Google account is refused with a clear message.
(An admin can also add students from the *Students* tab.)

### 1.4 Start
```bash
export GOOGLE_CLIENT_ID=xxxxxxxx.apps.googleusercontent.com
export GOOGLE_CLIENT_SECRET=xxxxxxxx
export DB_USER=root
export DB_PASSWORD=your_mysql_password
# optional: export DB_URL='jdbc:mysql://localhost:3306/room_swap_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'

mvn spring-boot:run
```
Open http://localhost:8080 (use `localhost`, not 127.0.0.1, to match the redirect URI).
Windows PowerShell: `$env:GOOGLE_CLIENT_ID="..."` instead of `export`.

---------------------------------------------------------------------------------------------------

## 2. Demo script (normal flow + exception flow)

Use two browsers / one normal + one incognito window.

**Normal flow**
1. Student 1 (Asha) signs in -> *My room* shows A-101.
2. *Request a swap* -> pick Vikram -> write a message -> *Send request*. Shows under *Sent* as Pending.
3. Student 2 (Vikram) signs in in the other window -> *Incoming* has a badge -> *Accept and swap rooms*.
4. Both students' *My room* now show each other's old rooms. Request status = Accepted.
5. Admin signs in -> *Rooms* shows the new occupants; *Swap requests* shows the history.

**Exception flow (all return clean messages, never a 500)**
| Try this | Result |
|---|---|
| Send a second request to the same student while one is pending | 409 "A pending swap request already exists..." |
| Request a swap with a student who has no room / yourself (via API) | 400 with message |
| Message longer than 500 characters (via API) | 400 + field error |
| Accept an already accepted/rejected/cancelled request | 409 "already been ..." |
| Student B accepts a request addressed to student C (via API) | 403 |
| Student 1 has a pending request to Student 2, then Student 2 accepts a request from Student 3 -> Student 1's request is auto-cancelled (cascade) | status Cancelled + explanation |
| Admin tries to give a room to a student who already has one | 409 |
| Admin deletes an occupied room / student with history | 409 |
| Duplicate room (same block + room number), duplicate roll number / e-mail | 409 |
| Blank / invalid fields in the admin forms | 400 listing each field |
| Log in with an unregistered Google account | Back on login page with message |
| Student opens `/api/admin/rooms` | 403 |
| Not logged in, open `/api/me` | 401 |

---------------------------------------------------------------------------------------------------

## 3. Architecture & "where do I change things?" (viva cheat-sheet)

```
Browser (static/index.html, app.js, style.css)
   |  JSON over HTTP, session cookie + X-XSRF-TOKEN
Controller   -> controller/*            (HTTP only: URL, status codes, @Valid)
Service      -> service/*               (business rules, @Transactional)
Repository   -> repository/*            (Spring Data JPA, locking queries)
Entity       -> entity/*                (JPA mapping, same as db/*.sql)
Cross-cutting: config/SecurityConfig, security/AppOidcUserService, exception/GlobalExceptionHandler
```

| I want to... | Change |
|---|---|
| Change who is Admin / Student, or how roles are decided | `security/AppOidcUserService` (role by e-mail lookup), `admins`/`students` tables |
| Protect a URL differently / add a role | `config/SecurityConfig` (`authorizeHttpRequests`) |
| Add a field to a student / room / request | SQL in `db/create_schema.sql` + `alter_schema.sql`, the `entity`, the `dto` record, `service/Mappers`, `static/app.js` |
| Change swap rules (e.g. limit one pending request per student) | `SwapService.create` |
| Change what accept does / cascade rules | `SwapService.accept`, `SwapService.cancelPendingInvolving` |
| Admin reassigning rooms behaviour | `HostelService.update` |
| Add a validation rule | annotations in `dto/*Request`; business checks in the `service` classes |
| Add / change an error message or HTTP status | `exception/GlobalExceptionHandler` and the exception thrown in the service |
| Add a new status (e.g. EXPIRED) | `SwapStatus`, `ck_swap_status` in `alter_schema.sql`, `.pill.X` in `style.css` |
| Change DB / OAuth settings | `application.properties` (reads env vars) |
| Change UI text or layout | `static/app.js`, `static/style.css` |

### How the swap works (`SwapService.accept`)
1. Lock the request row (`SELECT ... FOR UPDATE`), check it is PENDING and the caller is the recipient.
2. Lock both room rows in id order (no deadlocks).
3. Verify both students still hold the rooms recorded when the request was made; if not, cancel the request and return 409.
4. Swap occupants in three updates (room A -> NULL, room B -> student A, room A -> student B) because
   `hostel.student_id` is UNIQUE.
5. Mark ACCEPTED, then cancel every other PENDING request involving either student.
All in one transaction.

### Security notes
* Google login (OIDC) + role from database = RBAC. Admin and student endpoints are separated (`/api/admin/**`, `/api/student/**`).
* CSRF protection is ON (cookie `XSRF-TOKEN` echoed in header `X-XSRF-TOKEN` by `app.js`).
* User text is rendered with `textContent`, never `innerHTML` (no XSS). Students never see other students' e-mails.
* Hibernate `ddl-auto=none`: the SQL scripts own the schema.

---------------------------------------------------------------------------------------------------

## 4. Files
```
db/create_schema.sql   tables
db/alter_schema.sql    unique keys, FKs, CHECKs, indexes
db/insert_data.sql     seed data (edit e-mails!)
src/main/java/...      backend
src/main/resources/    application.properties, static front-end
```
Deliverable 2 (class diagram, OR mapping, scripts) is the separate PDF.
