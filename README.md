# CampusBite

Campus canteen pre-ordering web app — SECJ 3303 Internet Programming group project.

Students browse the menu, add items to a cart, pick a 15-minute pickup slot and place an order.
Kitchen staff work the orders on a board and keep daily stock up to date.
Admins manage the menu, pickup slots and users, and see sales reports.

## Team and modules

| Member  | Modules |
|---------|---------|
| Lawk    | M1 Authentication & Accounts · M2 User & Role Administration · shared set-up |
| Pasha   | M3 Menu Catalogue · M4 Menu & Stock Management |
| Hananeh | M5 Cart & Checkout · M6 Pickup Slots |
| Fatemeh | M7 Kitchen Order Board · M8 Order History & Reports |

Shared files (layout, navigation, CSS, `common` package, configuration, this README) belong to no module.

## Stack

Java 17 · Maven · Spring Boot 2.7.18 (Spring MVC, embedded Tomcat 9) · Thymeleaf ·
JdbcTemplate + MySQL 8 · H2 for tests · Bean Validation · BCrypt

## Set-up (once)

1. Install JDK 17, Maven 3.9+ and MySQL 8. Check: `java -version`, `mvn -v`.
2. Tell the app your MySQL root password (it is never committed):
   - Windows: `setx CAMPUSBITE_DB_PASSWORD "your-password"` (then open a NEW terminal)
   - Mac/Linux: `export CAMPUSBITE_DB_PASSWORD="your-password"`
   - Different MySQL user? also set `CAMPUSBITE_DB_USER`.
3. Create the database, tables and demo data. In the project folder:
   - Git Bash / Mac / Linux: `mysql -u root -p < db/load-all.sql`
   - Windows cmd: `"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p < db\load-all.sql`
   - MySQL Workbench: open and run `db/00_create_database.sql`, then `db/01` … `db/06`,
     then `db/seed/01` … `db/seed/03`, in that order.

Running `db/load-all.sql` again **resets** the database to the demo data.

## Run

```bash
mvn spring-boot:run
```

Open http://localhost:8080 — demo accounts (password `Pass123!`):
`student@campusbite.test`, `kitchen@campusbite.test`, `admin@campusbite.test`.

## Tests

```bash
mvn test
```

Tests use H2 (an in-memory database in MySQL mode) with the same `db/` scripts, so they don't need MySQL.

## Profiles

| Profile | Used for | Data |
|---------|----------|------|
| `mysql` (default) | running the app | MySQL, `Jdbc...Repository` classes |
| `test` | automated tests | H2 in memory, `Jdbc...Repository` classes |
| `memory` | Phase 1 only (Weeks 06-07) | `InMemory...Repository` classes, still used by fast unit tests |

## Code layout

```
src/main/java/com/campusbite/
  CampusBiteApplication.java   shared
  common/                      shared (home page, exceptions, error handling, clock)
  auth/  users/                Lawk    (M1, M2)
  menu/  menuadmin/            Pasha   (M3, M4)
  checkout/  slots/            Hananeh (M5, M6)
  kitchen/  reports/           Fatemeh (M7, M8)
src/main/resources/templates/<module>/   each module's pages
src/main/resources/templates/layout/     shared layout + navigation
db/00_create_database.sql      shared        db/01_users.sql + seed/01   Lawk
db/02_menu.sql, 06_reviews.sql + seed/02 Pasha
db/03_slots.sql, 04_orders.sql + seed/03 Hananeh
db/05_status_history.sql       Fatemeh
```
