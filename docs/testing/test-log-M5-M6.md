# Test log — M5 Cart & Checkout, M6 Pickup Slots (Hananeh)

Automated: `mvn test` (`CartTest`, `PickupCodeGeneratorTest`, `CheckoutServiceTest`, `CheckoutTransactionTest`,
`ConcurrencyTest`, `CartCheckoutControllerTest`, `CheckoutSecurityTest`, `JdbcOrderRepositoryTest`,
`InMemoryOrderRepositoryTest`, `SlotServiceTest`, `JdbcSlotRepositoryTest`, `SlotAdminControllerTest`).
The "Actual" column was filled from a run of the finished app on the H2 test database (MySQL mode, same
`db/` scripts) on 16 Nov 2026. **Before the demo, re-run every row on your MySQL** (`db/load-all.sql`)
and add the date and your initials.

| ID | Steps | Expected | Actual | Pass |
|----|-------|----------|--------|------|
| M5-01 | Add 2 x biryani | "2 x Chicken biryani added to your cart.", nav "Cart (2)" | As expected | ✔ |
| M5-02 | Add 11 x tea | "You can order at most 10 of one item." | As expected | ✔ |
| M5-03 | Fill the cart to 30 items, add one more | "An order can have at most 30 items." | As expected | ✔ |
| M5-04 | Add the sold-out kebab | "is sold out", button disabled | As expected | ✔ |
| M5-05 | Cart: quantity 0 / Remove | Line removed | As expected | ✔ |
| M5-06 | Open /checkout with an empty cart | Back to /cart | As expected | ✔ |
| M5-07 | Place order without a pickup time | "Please choose a pickup time" | As expected | ✔ |
| M5-08 | Place order correctly | Order page with a 6-character code; cart empty; stock reduced | As expected | ✔ |
| M5-09 | Second cart line has more than the stock left | Order refused, NOTHING saved, item removed from cart | As expected | ✔ |
| M5-10 | Price changed in the cart object (test) | Total uses the database price | As expected | ✔ |
| M5-11 | Two students buy the last portion at the same time (test) | Exactly one order | As expected | ✔ |
| M5-12 | Kitchen user opens /cart | 403 | As expected | ✔ |
| M6-01 | Generate 11:00-14:00 for a future day | "12 slot(s) created." | As expected | ✔ |
| M6-02 | Generate the same day again | "0 slot(s) created." | As expected | ✔ |
| M6-03 | Generate with a past date / capacity 0 / start after end | Error messages | As expected | ✔ |
| M6-04 | Edit capacity to 5 | "Capacity saved." | As expected | ✔ |
| M6-05 | Lower capacity below the active orders | "…can't be lower than N." | As expected | ✔ |
| M6-06 | Delete a slot with orders | "…has orders, so it can't be deleted…" | As expected | ✔ |
| M6-07 | Delete an unused slot | Slot gone | As expected | ✔ |
| M6-08 | Full slot at checkout | Not offered; forced POST gets "just filled up" | As expected | ✔ |
| M6-09 | Slot starting in 10 minutes | Not offered; forced POST refused (15-minute rule) | As expected | ✔ |
| M6-10 | Two students take the last place at the same time (test) | Exactly one order in the slot | As expected | ✔ |
| M6-11 | Student opens /admin/slots | 403 | As expected | ✔ |
| M6-12 | POST /checkout without CSRF token | 403 | As expected | ✔ |
