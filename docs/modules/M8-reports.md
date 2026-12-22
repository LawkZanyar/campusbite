# M8 Order History & Reports — owner: Fatemeh

**Job:** follow my orders and cancel if needed; see sales. **Roles:** STUDENT (history, cancel), ADMIN (report).

| CRUD | Where |
|------|-------|
| Read | My orders, order detail (code, items, timeline), sales report |
| Update | Cancel while PLACED (`POST /orders/{id}/cancel`) — status change + stock restored |

The sales report is an extra page; M8 passes the module rule because of **cancel**.

## Pages
| URL | Template |
|-----|----------|
| `GET /orders` | `reports/my-orders.html` |
| `GET /orders/{id}` | `reports/order-detail.html` — owner or staff, others get 404 |
| `POST /orders/{id}/cancel` | redirect back with `?cancelled` or an error |
| `GET /admin/reports?from=&to=` | `reports/sales.html` — summary, Chart.js bar chart, revenue per day, top 5 |

## Files
| File | Purpose |
|------|---------|
| `OrderHistoryService` | my orders, `getOrderForViewer` (404 rule), `cancel` (`@Transactional`) |
| `OrderHistoryController` | student pages |
| `ReportRepository` | read-only SQL: revenue per day, top items, counts per status |
| `ReportService` | range checks (from ≤ to, ≤ 92 days), default last 7 days, exclusive end |
| `SalesReport`, `DailySales`, `TopItem` | report data, chart labels/values |
| `ReportController` | report page (bad range → message + default report) |
| `db/seed/04_orders_demo.sql` | 40 demo orders over the last 3 days (+ items, history, past slots) |

## Important methods
- **`getOrderForViewer(viewer, id)`** — not owner and not staff → `NotFoundException` (404, not 403: don't reveal that the id exists).
- **`cancel(student, id)`** — owner check → `changeStatus(id, CANCELLED, student)` (only from PLACED) → `StockService.restore` per item; one transaction.
- **`ReportRepository.revenuePerDay`** — `SELECT CAST(created_at AS DATE), COUNT(*), SUM(total_iqd) … WHERE status='COLLECTED' AND created_at >= ? AND created_at < ? GROUP BY …`.
- **`ReportService.buildReport`** — `toExclusive = to + 1 day`.
- **Chart** — `<script th:inline="javascript">`: `/*[[${report.chartValues}]]*/` becomes an escaped JS array; `new Chart(...)`.

## 10 examiner questions
1. **Why 404 and not 403 for someone else's order?** 403 would confirm the order exists.
2. **Walk me through cancel.** Owner check, PLACED→CANCELLED via `OrderStatusService` (history row), restore each item's stock; all in one transaction.
3. **What if the kitchen already started?** PREPARING→CANCELLED is not allowed; exception, nothing changed.
4. **Why does cancel count as M8's Update?** It changes the order's status in the database.
5. **Explain the revenue query.** Collected orders only, grouped per day, half-open date range.
6. **Why `to + 1 day` exclusive?** `created_at` has a time; `< next midnight` includes the whole last day.
7. **How does data reach Chart.js safely?** Thymeleaf's JavaScript inlining writes escaped JS literals (no script injection).
8. **Why at most 92 days?** Keeps the report readable and the queries quick; checked in the service.
9. **What does the demo data contain?** 40 orders (33 collected, 4 cancelled, 3 no-show) with items and history, dated relative to `CURRENT_DATE`.
10. **Why does revenue use `unit_price_iqd`?** It is the price actually paid at order time.
