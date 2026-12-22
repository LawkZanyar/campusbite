# Test log — M7 Kitchen Order Board, M8 Order History & Reports (Fatemeh)

Automated: `mvn test` (`StatusFlowTest` — all 36 status pairs, `OrderStatusServiceTest`, `JdbcStatusHistoryRepositoryTest`,
`KitchenControllerTest`, `KitchenSecurityTest`, `OrderHistoryServiceTest`, `OrderHistoryControllerTest`, `ReportServiceTest`,
`SalesChartAndBoardRefreshTest`). The "Actual" column was filled from a run of the finished app on the H2 test database
(MySQL mode, same `db/` scripts) on 16 Nov 2026. **Before the demo, re-run every row on your MySQL**
(`db/load-all.sql` + `db/seed/04_orders_demo.sql`) and add the date and your initials.

| ID | Steps | Expected | Actual | Pass |
|----|-------|----------|--------|------|
| M7-01 | Kitchen opens /kitchen | Orders grouped by slot, "n orders" per slot | As expected | ✔ |
| M7-02 | PLACED → PREPARING → READY → COLLECTED with the buttons | Each step shown; history has 4 rows with names | As expected | ✔ |
| M7-03 | Force READY → PREPARING (POST) | "Can't move order #… from READY to PREPARING." | As expected | ✔ |
| M7-04 | Kitchen posts status=CANCELLED | "Only the student can cancel an order." | As expected | ✔ |
| M7-05 | NO_SHOW before slot end + 30 min | Refused with the 30-minute message | As expected | ✔ |
| M7-06 | NO_SHOW after slot end + 30 min (fixed clock test) | Allowed, history row | As expected | ✔ |
| M7-07 | Tick 1 PREPARING + 1 PLACED, bulk READY | "1 changed, 1 skipped" | As expected | ✔ |
| M7-08 | Bulk with nothing ticked | "Tick at least one order first." | As expected | ✔ |
| M7-09 | Wait 20 s on the board | "Updated hh:mm:ss", new orders appear | Fragment URL checked (200); the JavaScript itself still has to be checked in a browser | – |
| M7-10 | Student opens /kitchen | 403 | As expected | ✔ |
| M7-11 | Status POST without CSRF token | 403 | As expected | ✔ |
| M7-12 | Finished orders | Shown greyed at the bottom of their slot | As expected | ✔ |
| M8-01 | Student: My orders | Own orders, newest first | As expected | ✔ |
| M8-02 | Open own order | Big pickup code, items, timeline | As expected | ✔ |
| M8-03 | Another student opens that order | 404 page | As expected | ✔ |
| M8-04 | Kitchen opens the order | Shown, with "Full status history" link | As expected | ✔ |
| M8-05 | Cancel a PLACED order | CANCELLED, stock of its items back up | As expected | ✔ |
| M8-06 | Cancel a PREPARING order (forced POST) | Error message, nothing changed | As expected | ✔ |
| M8-07 | Admin: Reports (default) | Last 7 days, totals, top 5, chart | As expected | ✔ |
| M8-08 | Range with from after to | "The start date must be on or before the end date." + default report | As expected | ✔ |
| M8-09 | Range longer than 92 days | "Please choose at most 92 days." | As expected | ✔ |
| M8-10 | Order at 23:59 on the last day | Counted for that day | As expected | ✔ |
| M8-11 | Kitchen opens /admin/reports | 403 | As expected | ✔ |
| M8-12 | Load `db/seed/04_orders_demo.sql` | 40 orders: 33 collected, 4 cancelled, 3 no-show | As expected (H2) | ✔ |
