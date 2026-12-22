# M5 Cart & Checkout — owner: Hananeh

**Job:** put together an order and place it for a pickup time. **Role:** STUDENT.

| CRUD | Where |
|------|-------|
| Create | Cart lines (`POST /cart/add`), the order (`POST /checkout`) |
| Read | Cart page, checkout page |
| Update / Delete | Change quantity, remove a line (`POST /cart/update`, `/cart/remove`) |

## Pages
| URL | Template |
|-----|----------|
| `POST /cart/add` (from the item page) | flash message back on the item page |
| `GET /cart`, `POST /cart/update`, `POST /cart/remove` | `checkout/cart.html` |
| `GET/POST /checkout` | `checkout/checkout.html` → `redirect:/orders/{id}?placed` |

## Files
| File | Purpose |
|------|---------|
| `Cart`, `CartLine` | session cart; rule 5: ≤ 10 per item, ≤ 30 per order, no sold-out items |
| `CartService` | one cart per session (attribute `"cart"`), reads items from Pasha's `MenuService` |
| `CartController`, `CartCountAdvice` | cart pages; `cartCount` for the nav on every page |
| `Order`, `OrderItem`, `OrderStatus` | **contract** models (used by kitchen, history, reviews) |
| `OrderRepository` (+ `InMemory…`, `Jdbc…`) | **contract**: save, findById(ForUpdate), byUser, bySlotDate, updateStatus, hasCollectedItem |
| `PickupCodeGenerator` | 6 characters, `SecureRandom`, no 0/O/1/I |
| `CheckoutForm`, `CheckoutService`, `CheckoutController` | place the order |
| `db/04_orders.sql` | `orders`, `order_items` |

## `placeOrder` step by step (`@Transactional`)
1. Empty cart → `BusinessException`.
2. Slot: `checkCutoff` (≥ 15 minutes ahead) and `checkCapacityForUpdate` (`SELECT … FOR UPDATE`, count active orders).
3. For each line: read the item again (DB price!), not available → error, `StockService.decrement` (atomic UPDATE, may throw `OutOfStockException`).
4. Build the order (PLACED, total from DB prices, `SecureRandom` code, note, createdAt from the `Clock`), `orderRepository.save` (`INSERT` + `KeyHolder`, then the lines).
5. `OrderStatusService.recordNewOrder` (first history row).
Any `RuntimeException` → Spring rolls back steps 2–5. The controller then removes a sold-out item from the cart.

## Request flow
`POST /checkout` → Security (STUDENT, CSRF) → `CheckoutController.placeOrder` (`@Valid`) → `CheckoutService.placeOrder` → slot/menu/stock/order repositories → commit → `cart.clear()` → `redirect:/orders/{id}?placed`.

## 10 examiner questions
1. **Why keep the cart in the session?** It must survive between pages but isn't an order yet.
2. **Walk me through placeOrder.** See the 5 steps above; one transaction.
3. **Why read prices from the DB?** The cart came from the browser/session; the server recalculates (tested: a changed cart price is ignored).
4. **Why store `unit_price_iqd`?** Old orders keep the price actually paid.
5. **What does `KeyHolder` do?** Gives the AUTO_INCREMENT id of the new order, needed for its lines.
6. **Why `SecureRandom`?** `Random` is predictable; codes could be guessed.
7. **Why redirect after placing?** Post/Redirect/Get: refreshing doesn't place a second order.
8. **What if two students buy the last portion at once?** The atomic stock UPDATE lets only one succeed (`ConcurrencyTest`).
9. **Which exceptions roll back?** RuntimeExceptions: `BusinessException`, `OutOfStockException`, `SlotFullException`.
10. **How does the nav know the cart size?** `CartCountAdvice` (`@ControllerAdvice` + `@ModelAttribute("cartCount")`).
