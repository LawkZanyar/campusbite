# Test log — M1 Authentication & Accounts, M2 User & Role Administration (Lawk)

Automated: `mvn test` (classes `AuthServiceTest`, `RegisterFormValidationTest`, `UserAdminServiceTest`,
`JdbcUserRepositoryTest`, `AccessControlTest`, `AccessMatrixTest`). The "Actual" column was filled from
a run of the finished app on the H2 test database (MySQL mode, same `db/` scripts) on 16 Nov 2026.
**Before the demo, re-run every row on your MySQL** (`db/load-all.sql`) and add the date and your initials.

| ID | Steps | Expected | Actual | Pass |
|----|-------|----------|--------|------|
| M1-01 | Register with all fields empty | Red error under each field, nothing saved | As expected | ✔ |
| M1-02 | Register with password `abcdefgh` | "Password must contain at least one digit" | As expected | ✔ |
| M1-03 | Register with two different passwords | "The two passwords do not match." | As expected | ✔ |
| M1-04 | Register with `STUDENT@campusbite.test` (existing, other case) | "An account with this email already exists." | As expected | ✔ |
| M1-05 | Register correctly | Redirect to login with "Account created"; row in `users` with BCrypt hash | As expected | ✔ |
| M1-06 | Log in with wrong password | "Invalid email or password." | As expected | ✔ |
| M1-07 | Log in as a deactivated user | Same message, not logged in | As expected | ✔ |
| M1-08 | Open `/orders` logged out, then log in | Login page, then back on `/orders` | As expected | ✔ |
| M1-09 | Profile: change name | "Your profile was saved", nav shows new name | As expected | ✔ |
| M1-10 | Change password with wrong current password | "Your current password is not correct." | As expected | ✔ |
| M1-11 | Change password correctly, log out, log in with new one | Login works with the new password only | As expected | ✔ |
| M1-12 | Log out | Back on the menu, `/profile` asks for login | As expected | ✔ |
| M2-01 | Admin: search "kitchen" | Only the kitchen user listed | As expected | ✔ |
| M2-02 | New staff account with role empty and bad email | Field errors | As expected | ✔ |
| M2-03 | New KITCHEN account | Listed; can log in with the temporary password | As expected | ✔ |
| M2-04 | Admin deactivates own account | "You cannot deactivate your own account." | As expected | ✔ |
| M2-05 | Admin changes own role to KITCHEN | "You cannot remove your own admin role." | As expected | ✔ |
| M2-06 | Two admins; one deactivates the other, then tries to demote the last active admin | "There must always be at least one active admin." | As expected | ✔ |
| M2-07 | Deactivate a student | Student can't log in | As expected | ✔ |
| M2-08 | Student opens `/admin/users` | 403 page | As expected | ✔ |
| M2-09 | Kitchen opens `/admin/users` | 403 page | As expected | ✔ |
| M2-10 | POST to `/admin/users/new` without CSRF token (curl) | 403 | As expected | ✔ |
