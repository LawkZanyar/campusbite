# Test log — M3 Menu Catalogue, M4 Menu & Stock Management (Pasha)

Automated: `mvn test` (`MenuServiceTest`, `MenuFilterTest`, `MenuControllerTest`, `JdbcMenuRepositoryTest`,
`ReviewServiceTest`, `ReviewControllerTest`, `MenuSecurityTest`, `MenuAdminServiceTest`, `StockServiceTest`,
`ItemFormValidationTest`, `MenuAdminControllerTest`, `ImageStorageTest`). The "Actual" column was filled from
a run of the finished app on the H2 test database (MySQL mode, same `db/` scripts) on 16 Nov 2026.
**Before the demo, re-run every row on your MySQL** (`db/load-all.sql`) and add the date and your initials.

| ID | Steps | Expected | Actual | Pass |
|----|-------|----------|--------|------|
| M3-01 | Open /menu | 4 categories in order, prices like "5,000 IQD" | As expected | ✔ |
| M3-02 | Drinks tab + Vegetarian only | Only vegetarian drinks | As expected | ✔ |
| M3-03 | Search "kebab" | Kebab sandwich only | As expected | ✔ |
| M3-04 | Search "%" | "No items match your filters." | As expected | ✔ |
| M3-05 | Choose a filter, reopen /menu | Same filter (cookie `menuFilter`) | As expected | ✔ |
| M3-06 | Clear filters | Whole menu, cookie deleted | As expected | ✔ |
| M3-07 | /menu/items/999 | 404 page | As expected | ✔ |
| M3-08 | Student who never collected item opens its review form | Back to the item with a message | As expected | ✔ |
| M3-09 | After a COLLECTED order: review without rating | "Please choose a rating" | As expected | ✔ |
| M3-10 | Review 5 stars, then edit to 4 | One review, average "4.0 / 5 (1 review)" | As expected | ✔ |
| M3-11 | Delete my review from "My reviews" | Removed, "Review deleted." | As expected | ✔ |
| M3-12 | Sort "Price: high to low" | Most expensive first in each category | As expected | ✔ |
| M4-01 | New item with empty name and price "abc" | Field errors | As expected | ✔ |
| M4-02 | New item with a PNG photo | Item listed with the photo | As expected | ✔ |
| M4-03 | Upload a GIF | "Please upload a JPEG or PNG image." | As expected | ✔ |
| M4-04 | Edit price only | Today's stock unchanged | As expected | ✔ |
| M4-05 | Delete an item that has orders | "…has orders, so it can't be deleted…" | As expected | ✔ |
| M4-06 | Add category "drinks" (exists) | "A category called … already exists." | As expected | ✔ |
| M4-07 | Delete "Hot meals" | "Move or delete its items first." | As expected | ✔ |
| M4-08 | Stock: biryani 3, Kubba sold out, Save | Menu shows "3 left today" and "Sold out" | As expected | ✔ |
| M4-09 | Stock: type "abc" | Error, nothing saved | As expected | ✔ |
| M4-10 | Kitchen opens /admin/items | 403 | As expected | ✔ |
| M4-11 | Order more than the stock left | Order refused, stock unchanged (rollback) | As expected | ✔ |
| M4-12 | POST /admin/items/new without CSRF token | 403 | As expected | ✔ |
