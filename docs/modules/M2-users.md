# M2 User & Role Administration — owner: Lawk

**Job:** manage who can use the system and what they can do. **Role:** ADMIN.

| CRUD | Where |
|------|-------|
| Create | New staff account (`POST /admin/users/new`) |
| Read | User list + search (`GET /admin/users?q=`), user detail |
| Update | Change role, activate/deactivate (`POST /admin/users/{id}/role`, `/active`) |

## Pages
| URL | Template |
|-----|----------|
| `GET /admin/users?q=` | `users/list.html` — table, search box, "Manage" links |
| `GET/POST /admin/users/new` | `users/new.html` — staff form (KITCHEN/ADMIN, temporary password) |
| `GET /admin/users/{id}` | `users/detail.html` — role select, Activate/Deactivate button |

## Files
| File | Purpose |
|------|---------|
| `Role` | enum STUDENT, KITCHEN, ADMIN |
| `User` | one row of `users` |
| `UserRepository` | contract: findByEmail, findById, findAll(search), save, update, countActiveAdmins |
| `InMemoryUserRepository` | Phase 1 store (profile `memory`), still used by fast unit tests |
| `JdbcUserRepository` | MySQL version with `JdbcTemplate`, `KeyHolder`, `RowMapper` |
| `StaffForm` | validated staff form |
| `UserAdminService` | rules incl. business rule 7 |
| `UserAdminController` | admin pages |
| `db/01_users.sql`, `db/seed/01_users.sql` | table + 3 demo users (password `Pass123!`) |

## Important methods
- **`UserAdminService.createStaff(form)`** — role must be KITCHEN/ADMIN, email unused → BCrypt → save.
- **`changeRole(actorId, targetId, role)`** — can't remove your own ADMIN role; the last active admin can't lose ADMIN.
- **`setActive(actorId, targetId, active)`** — can't deactivate yourself or the last active admin.
- **`JdbcUserRepository.findAll(search)`** — `WHERE LOWER(full_name) LIKE ? OR LOWER(email) LIKE ?`, `ORDER BY CASE role …, full_name`.
- **`JdbcUserRepository.save(user)`** — `INSERT` with `new String[]{"id"}` + `KeyHolder` → generated id.

## Request flows
- **Change role:** `POST /admin/users/5/role` → Security (`/admin/**` ADMIN, CSRF) → `UserAdminController.changeRole` (actor from session, target from URL) → `UserAdminService.changeRole` (rule 7, `countActiveAdmins`) → `UPDATE users …` → flash message → `redirect:/admin/users/5`.
- **Search:** `GET /admin/users?q=kit` → `listUsers` → `SELECT … LIKE ?` → `users/list.html`.

## 10 examiner questions
1. **How is a student stopped from opening /admin/users?** `SecurityConfig`: `/admin/**` hasRole ADMIN → 403.
2. **401 vs 403?** Not logged in → redirect to login; logged in with the wrong role → 403.
3. **Why can't an admin deactivate themselves?** Rule 7: they could lock everybody out; plus the "last active admin" check.
4. **How is the role text turned into a Role?** Spring converts the request value to the enum; invalid values can't be converted.
5. **Walk through `JdbcUserRepository.findByEmail`.** `query(SQL with ?, rowMapper, email)` → list → empty = `Optional.empty()`.
6. **What does the RowMapper do?** Copies each column of the current `ResultSet` row into a `User`.
7. **Why a temporary password for staff?** The admin creates the account; the staff member changes it on their profile.
8. **What prevents SQL injection in search?** The pattern is a `?` parameter; the SQL text is fixed.
9. **Why is `email` UNIQUE in the table?** The database itself refuses duplicates even if Java checks were skipped.
10. **Why does the service check the role although the select only offers KITCHEN/ADMIN?** Browsers can send any value; rules must be enforced on the server.
