# M7 Kitchen Order Board — owner: Fatemeh

**Job:** work through today's orders until they're collected. **Roles:** KITCHEN, ADMIN.

| CRUD | Where |
|------|-------|
| Read | Board by slot, order history page |
| Update | Change status (single button, bulk "Mark ticked orders READY") |
| Create | A history row for every change (`order_status_history`) |

## Pages
| URL | Template |
|-----|----------|
| `GET /kitchen?date=` | `kitchen/board.html` — one column per slot, cards with buttons, auto-refresh |
| `GET /kitchen/fragment?date=` | only the `board` fragment (used by `static/js/kitchen.js` every 20 s) |
| `POST /kitchen/orders/{id}/status` | one status button |
| `POST /kitchen/orders/bulk-status` | ticked checkboxes (`orderIds`) |
| `GET /kitchen/orders/{id}` | `kitchen/order.html` — order + full status history |

## Files
| File | Purpose |
|------|---------|
| `StatusFlow` | **the** transition rules: PLACED→PREPARING/CANCELLED, PREPARING→READY, READY→COLLECTED/NO_SHOW |
| `OrderStatusService` | **contract**: `changeStatus` (lock, rule, NO_SHOW time, update, history), `recordNewOrder`, `getHistory` |
| `StatusChange`, `StatusHistoryRepository` (+ `InMemory…`, `Jdbc…`) | history rows |
| `InvalidStatusTransitionException`, `BulkResult` | errors and bulk result |
| `KitchenBoardService`, `BoardCard` | board grouped by slot (open first, finished last), kitchen buttons (no CANCELLED), bulk |
| `KitchenController` | pages above |
| `db/05_status_history.sql` | history table |

## `changeStatus` step by step (`@Transactional`)
1. `orderRepository.findByIdForUpdate(id)` — `SELECT id FROM orders WHERE id = ? FOR UPDATE` locks the row.
2. `StatusFlow.canMove(current, next)` else `InvalidStatusTransitionException`.
3. NO_SHOW only when now ≥ slot end + 30 minutes (injected `Clock`).
4. `UPDATE orders SET status = ?` and `INSERT INTO order_status_history …` — both or neither.

## 10 examiner questions
1. **Explain `canMove`.** A `switch` on the current status; everything not listed is false; the rule exists once.
2. **Walk me through `changeStatus`.** Lock, check, time rule, update, history — one transaction.
3. **Why lock the order row?** Two staff clicking at once can't both change from the same old status.
4. **How does bulk receive the ticked orders?** `@RequestParam(value="orderIds", required=false) List<Long>`; nothing ticked → null.
5. **Why does one bad order not stop bulk?** Each change is its own try/catch and its own transaction (called through the Spring proxy).
6. **Why can't the kitchen cancel?** Only the student cancels, and cancel must restore stock (M8).
7. **How is the board grouped?** Loop into a `LinkedHashMap` keyed by slot label, open orders first.
8. **How does the auto-refresh work?** `kitchen.js` fetches `/kitchen/fragment` every 20 s and replaces the board HTML; it pauses while boxes are ticked.
9. **Why `form="bulkForm"` on the checkboxes?** HTML forms can't be nested; the attribute links the checkbox to the bulk form.
10. **What is in `order_status_history`?** order, from, to, who (FK users), when — one row per change, the first with from = NULL.
