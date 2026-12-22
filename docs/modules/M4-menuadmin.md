# M4 Menu & Stock Management — owner: Pasha

**Job:** keep the menu, prices and today's stock correct. **Roles:** ADMIN (items, categories), KITCHEN + ADMIN (stock).

| CRUD | Where |
|------|-------|
| Create | New item (with photo), new category |
| Read | Item list, categories, today's stock |
| Update | Edit item, rename category, set today's stock / sold out, reset the day |
| Delete | Delete an item that was never ordered, delete an empty category |

## Pages
| URL | Template |
|-----|----------|
| `GET /admin/items` | `menuadmin/items.html` — photo, price, stock, Edit/Delete |
| `GET/POST /admin/items/new`, `/admin/items/{id}/edit` | `menuadmin/item-form.html` (multipart: photo upload) |
| `POST /admin/items/{id}/delete` | refused if the item has orders |
| `GET/POST /admin/categories`, `…/{id}/rename`, `…/{id}/delete` | `menuadmin/categories.html` |
| `GET/POST /kitchen/stock`, `POST /kitchen/stock/reset` | `menuadmin/stock.html` |

## Files
| File | Purpose |
|------|---------|
| `ItemForm`, `CategoryForm` | validated forms (price 250–100,000, stock 0–1000, name ≤ 100 …) |
| `MenuAdminService` | create/edit/delete items, categories (unique name, no delete with items) |
| `MenuAdminController` | admin pages |
| `StockService` | **contract**: `decrement` (checkout), `restore` (cancel); stock page save/reset |
| `OutOfStockException` | thrown by `decrement`; rolls back the order |
| `StockController` | stock page (`@RequestParam Map<String,String>`) |
| `ImageStorage` | JPEG/PNG ≤ 2 MB, UUID file name, saved in `uploads/` |
| `ImageWebConfig` | serves `uploads/` at `/images/**` |

## Important methods
- **`JdbcMenuRepository.decrementStock`** — `UPDATE … SET stock_left = stock_left - ? WHERE id = ? AND (stock_left IS NULL OR stock_left >= ?)`; 0 rows = not enough → `OutOfStockException`.
- **`StockService.decrement/restore`** — no own `@Transactional`: they join the caller's transaction (placeOrder, cancel).
- **`StockService.saveStock(form)`** — first parse and check all values, then save (one typo saves nothing).
- **`MenuAdminService.updateItem`** — today's stock reset only if the daily stock changed; a new photo replaces the old one.
- **`ImageStorage.store(file)`** — content type check, size check, `UUID.randomUUID() + ".png"`, `Files.copy` into the folder.

## Request flow (new item with photo)
`POST /admin/items/new` (multipart, CSRF token inside) → Security (`/admin/**` ADMIN) → `MenuAdminController.create` (`@Valid ItemForm`, the file is bound to `image`) → `MenuAdminService.createItem` → `ImageStorage.store` → `JdbcMenuRepository.saveItem` (`INSERT` + `KeyHolder`) → `redirect:/admin/items?created`.

## 10 examiner questions
1. **Why is delete a POST form, not a link?** GET must not change data; POST also carries the CSRF token.
2. **How does edit reuse the new-item form?** Same template; `itemId` null or not picks title and `th:action`.
3. **Explain the stock UPDATE.** Check and change in one atomic statement; 0 rows changed means not enough stock.
4. **Why no `@Transactional` on `StockService`?** It joins placeOrder/cancel's transaction so stock and order succeed or fail together.
5. **Category with items deleted?** Refused: "Move or delete its items first" (the foreign key would refuse too).
6. **How is the upload kept safe?** Only JPEG/PNG, ≤ 2 MB, never the user's file name (UUID instead), stored outside the code.
7. **Why not use the original file name?** It could contain `../` (path traversal), overwrite another file, or be a script name.
8. **How does the photo get a URL?** `ImageWebConfig` maps `/images/**` to the upload folder.
9. **What does `enctype="multipart/form-data"` do?** Lets the browser send the file bytes together with the fields.
10. **How does the stock page read many inputs?** `@RequestParam Map<String,String>`: keys like `left_3`, `soldOut_3`.
