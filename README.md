# CampusBite

Campus canteen pre-ordering web app — SECJ 3303 Internet Programming group project.

Students browse the menu, add items to a cart, pick a 15-minute pickup slot, place an order and get a
pickup code. Kitchen staff work the orders on a board and keep daily stock up to date. Admins manage the
menu, pickup slots and users, and see sales reports.

## Roles

| Role | Can do |
|------|--------|
| STUDENT | register, browse/search the menu, cart, checkout, my orders + cancel, reviews |
| KITCHEN | kitchen board (single + bulk status changes), today's stock |
| ADMIN | everything KITCHEN can do + menu items/categories, pickup slots, users, sales report |

## Team and modules

| Member | Modules | Package |
|--------|---------|---------|
| Lawk | M1 Authentication & Accounts · M2 User & Role Administration · shared set-up | `auth`, `users`, `common` |
| Pasha | M3 Menu Catalogue · M4 Menu & Stock Management | `menu`, `menuadmin` |
| Hananeh | M5 Cart & Checkout · M6 Pickup Slots | `checkout`, `slots` |
| Fatemeh | M7 Kitchen Order Board · M8 Order History & Reports | `kitchen`, `reports` |

Each module's walkthrough is in `docs/modules/`, its test log in `docs/testing/`.
Shared files (layout, navigation, CSS, `common`, configuration, this README) belong to no module.

## Stack

Java 17 · Maven · Spring Boot 2.7.18 (Spring MVC, embedded Tomcat 9) · Thymeleaf · Spring Security ·
JdbcTemplate + MySQL 8 · H2 for tests · Bean Validation · BCrypt · Chart.js (sales chart)

## Set-up (once)

1. Install JDK 17, Maven 3.9+ and MySQL 8. Check: `java -version`, `mvn -v`.
2. Tell the app your MySQL password (never committed):
   - Windows: `setx CAMPUSBITE_DB_PASSWORD "your-password"` (then open a NEW terminal)
   - Mac/Linux: `export CAMPUSBITE_DB_PASSWORD="your-password"`
   - Different MySQL user? also set `CAMPUSBITE_DB_USER`.
3. Create the database with tables and demo data (from the project folder):
   - Git Bash / Mac / Linux: `mysql -u root -p < db/load-all.sql`
   - Windows cmd: `"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p < db\load-all.sql`
   - MySQL Workbench: run `db/00` … `db/06`, then `db/seed/01` … `db/seed/03`, in order.
4. Optional — 3 days of past orders for the sales report:
   `mysql -u root -p campusbite < db/seed/04_orders_demo.sql`

Running `db/load-all.sql` again **resets** everything.

## Run

```bash
mvn spring-boot:run
```

Open http://localhost:8080 — demo accounts (password `Pass123!`):
`student@campusbite.test`, `kitchen@campusbite.test`, `admin@campusbite.test`.
Uploaded menu photos are saved in the `uploads/` folder next to `pom.xml`.

## Tests

```bash
mvn test
```

Tests use H2 (in-memory, MySQL mode) with the same `db/` scripts, so they don't need MySQL. They cover
every module's service rules, the SQL of every repository, every page's role rules (MockMvc +
Spring Security test), CSRF protection, transactions/rollback and two concurrency cases.

## Architecture

```
browser -> Spring Security filter chain (CSRF, login, URL rules by role)
        -> DispatcherServlet -> @Controller (validate, one service call, Model, view name)
        -> @Service (business rules, @Transactional) -> Repository (JdbcTemplate SQL) -> MySQL
        <- Thymeleaf template (layout/main.html fragments) <- HTML
```

## Profiles

| Profile | Used for | Data |
|---------|----------|------|
| `mysql` (default) | running the app | MySQL, `Jdbc...Repository` classes |
| `test` | automated tests | H2 in memory, same `db/` scripts |
| `memory` | Phase 1 only (Weeks 06-07) | `InMemory...Repository` classes, still used by fast unit tests |
