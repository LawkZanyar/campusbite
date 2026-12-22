# M3 Menu Catalogue — owner: Pasha

**Job:** find food on the menu and review items I've had. **Role:** STUDENT (browsing is public).

| CRUD | Where |
|------|-------|
| Read | Menu list (filter, search, sort), item detail with reviews |
| Create / Update | Write or edit my review (`POST /menu/items/{id}/review`) |
| Delete | Delete my review (`POST /reviews/{id}/delete`) |

## Pages
| URL | Template |
|-----|----------|
| `GET /menu?category=&veg=&q=&sort=` | `menu/list.html` — tabs, veg filter, search, sort, cards with stars and badges |
| `GET /menu/clear-filters` | deletes the filter cookie, redirect to `/menu` |
| `GET /menu/items/{id}` | `menu/detail.html` — photo, price, stock, add-to-cart, average rating, reviews |
| `GET/POST /menu/items/{id}/review` | `menu/review-form.html` — 5 radio buttons + comment |
| `GET /reviews/mine`, `POST /reviews/{id}/delete` | `menu/my-reviews.html` |

## Files
| File | Purpose |
|------|---------|
| `Category`, `MenuItem` | models; `MenuItem.isSoldOut()`, `getPriceLabel()`, `getRatingLabel()`, `isPopular()` |
| `MenuRepository` (+ `InMemory…`, `Jdbc…`) | contract for categories, items and stock |
| `MenuService` | grouped menu (`LinkedHashMap`), whitelisted sort, `findById` (contract for checkout) |
| `MenuFilter` | filter remembered in the `menuFilter` cookie ("3\|1"), 30 days, HttpOnly |
| `MenuController` | list, clear filters, detail |
| `Review`, `ReviewForm`, `RatingSummary`, `ItemReviews` | review data |
| `ReviewRepository` | JDBC: by item/user, insert, update, `deleteOwn`, `AVG/COUNT` summary |
| `ReviewService` | business rule 8 (only after a COLLECTED order, one per student per item) |
| `ReviewController` | review form, my reviews, delete |
| `db/02_menu.sql`, `db/06_reviews.sql`, `db/seed/02_menu.sql` | tables + demo menu |

## Important methods
- **`MenuService.getMenuGrouped(cat, veg, q, sort)`** — repository query (filters as `?` params, `LIKE … ESCAPE '!'`), Java sort from a fixed list, loop over categories in `sort_order`, skip empty ones.
- **`MenuController.list`** — no parameters → use the cookie; parameters → save them in the cookie.
- **`ReviewService.canReview(user, item)`** — student AND `orderRepository.hasCollectedItem` (Hananeh's contract).
- **`ReviewService.saveReview`** — existing review → `UPDATE`, else `INSERT` (UNIQUE item+user).
- **`ReviewRepository.deleteOwn(id, userId)`** — `DELETE … WHERE id = ? AND user_id = ?`; 0 rows → 404.

## Request flow (item page)
`GET /menu/items/5` → Security (public) → `MenuController.detail` → `MenuService.findById` (`SELECT … JOIN categories …`) + `ReviewService.getItemReviews` (`SELECT … JOIN users`, `AVG/COUNT`) → `menu/detail.html`.

## 10 examiner questions
1. **Walk through `MenuController.list`.** Reads category/veg/q/sort; no filter → cookie; else save cookie; one service call; model; `"menu/list"`.
2. **How does the filter cookie work?** `new Cookie("menuFilter","3|1")`, max age 30 days, HttpOnly, path "/"; read with `@CookieValue`.
3. **Why `LinkedHashMap`?** Keeps the categories in `sort_order`.
4. **How does search avoid SQL injection and wildcard tricks?** `?` parameters; `%`, `_`, `!` escaped with `ESCAPE '!'`.
5. **Why is sort a whitelist?** Only 4 known values map to comparators; anything else → by name. User text never becomes code or SQL.
6. **Who can write a review?** A student with a COLLECTED order containing the item (`hasCollectedItem`, `SELECT EXISTS`).
7. **Why `UNIQUE (menu_item_id, user_id)`?** One review per student per item; saving again updates.
8. **How does delete make sure it's my review?** `AND user_id = ?`; 0 rows → `NotFoundException` (404).
9. **How is the average calculated?** `SELECT AVG(rating), COUNT(*)`; shown with one decimal, "No reviews yet" when 0.
10. **What does `sec:authorize` do on the item page?** Hides add-to-cart for staff; the real block is SecurityConfig (`/cart/**` STUDENT).
