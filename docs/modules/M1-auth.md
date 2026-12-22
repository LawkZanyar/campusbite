# M1 Authentication & Accounts — owner: Lawk

**Job:** create an account, log in/out and keep my profile up to date. **Role:** everybody.

| CRUD | Where |
|------|-------|
| Create | Register (`POST /register`) |
| Read | Profile page (`GET /profile`) |
| Update | Edit name (`POST /profile`), change password (`POST /profile/password`) |

## Pages
| URL | Template | What it does |
|-----|----------|--------------|
| `GET/POST /register` | `auth/register.html` | New STUDENT account, validated, BCrypt hash |
| `GET /login`, `POST /login` (Spring Security) | `auth/login.html` | Log in with email + password; `?error` on failure |
| `POST /logout` (Spring Security) | — | Ends the session, back to the menu |
| `GET/POST /profile` | `auth/profile.html` | Shows email, role, member since; edit the name |
| `GET/POST /profile/password` | `auth/password.html` | Change password (current password required) |

## Files
| File | Purpose |
|------|---------|
| `SessionUser` | Small object in the session (id, name, email, role) — no password hash |
| `CurrentUser` | Static helper `get/require/store` used by every module |
| `PasswordConfig` | `@Bean PasswordEncoder` = BCrypt |
| `RegisterForm`, `ProfileForm`, `PasswordForm` | Form objects with Bean Validation annotations |
| `AuthService` | Rules: register, update profile, change password |
| `AuthController`, `ProfileController` | Thin controllers: validate, call one service method, redirect |
| `SecurityConfig` | `SecurityFilterChain`: URL rules per role, form login, logout, CSRF |
| `AppUserDetailsService` | Loads a user by email for Spring Security (hash, role, enabled) |
| `LoginSuccessHandler` | Stores the `SessionUser` in the session, then goes to the saved page |

## Important methods
- **`AuthService.register(form)`** — passwords equal? → email lower-cased and unused? → `encode()` → save a STUDENT. Throws `BusinessException` with a readable message.
- **`AuthService.changePassword(userId, form)`** — `matches(current, hash)` → new ≠ current → new = confirm → save the new hash.
- **`AppUserDetailsService.loadUserByUsername(email)`** — builds `User.withUsername(email).password(hash).roles(role).disabled(!active)`; Spring Security compares the password with BCrypt.
- **`LoginSuccessHandler.onAuthenticationSuccess`** — `CurrentUser.store(session, new SessionUser(...))`, then `super` redirects to the saved request or `/`.
- **`SecurityConfig.securityFilterChain`** — public pages `permitAll`; `/admin/**` ADMIN; `/kitchen/**` KITCHEN/ADMIN; student pages STUDENT; everything else authenticated.

## Request flows
- **Register:** browser → `POST /register` → Security (CSRF ok, public) → `AuthController.register` → `@Valid` → `AuthService.register` → `UserRepository.save` (`INSERT INTO users`) → `redirect:/login?registered`.
- **Login:** `POST /login` → `UsernamePasswordAuthenticationFilter` → `AppUserDetailsService` (`SELECT … FROM users WHERE email = ?`) → BCrypt `matches` → `LoginSuccessHandler` → redirect.
- **Profile:** `GET /profile` → authenticated? → `ProfileController` → `AuthService.getUser` → `profile.html`.

## 10 examiner questions
1. **What happens on register?** `@Valid` checks the annotations; the service checks matching passwords and a free email, hashes with BCrypt and saves a STUDENT; then redirect (PRG).
2. **Why BCrypt?** Salted, slow, one-way: a leaked database doesn't reveal passwords and equal passwords get different hashes.
3. **Why the same message for every login failure?** So attackers can't find out which emails exist.
4. **What does the SecurityFilterChain do?** Filters before Spring MVC: login/logout, URL rules by role, session, CSRF check.
5. **What is CSRF and how are we protected?** Forged POSTs from another site; every form has a secret token (added by `th:action`), POSTs without it get 403.
6. **How is session fixation prevented?** Spring Security changes the session id at login.
7. **Why does change password ask for the current password?** So someone at an unlocked computer can't take over the account.
8. **How do other modules know who is logged in?** `CurrentUser.require(session)` reads the `SessionUser` stored by `LoginSuccessHandler`.
9. **How is a deactivated user stopped?** `disabled(!active)` in `AppUserDetailsService`; Spring Security refuses the login.
10. **Why is logout a POST?** GET must not change state, and the POST carries the CSRF token.
