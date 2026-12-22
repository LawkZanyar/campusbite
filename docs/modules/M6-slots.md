# M6 Pickup Slots — owner: Hananeh

**Job:** set up the pickup times and how many orders each takes. **Role:** ADMIN.

| CRUD | Where |
|------|-------|
| Create | Generate a day's 15-minute slots (`POST /admin/slots`) |
| Read | Slot list by date with used/remaining places |
| Update | Edit capacity (`POST /admin/slots/{id}/edit`) |
| Delete | Delete an unused slot (`POST /admin/slots/{id}/delete`) |

## Files
| File | Purpose |
|------|---------|
| `PickupSlot` | date, start, end, capacity, `used` (counted, not stored); `getRemaining()`, `getLabel()` |
| `SlotRepository` (+ `InMemory…`, `Jdbc…`) | findByDate (with used counts), exists, save, updateCapacity, delete, counts, `lockSlot` |
| `SlotGenerator` | the `while` loop that cuts a time range into 15-minute slots |
| `SlotService` | **contract** for checkout: `findAvailableForCheckout`, `checkCutoff`, `checkCapacityForUpdate`; admin rules |
| `SlotForm`, `SlotCapacityForm`, `SlotFullException` | forms and the "full" exception |
| `SlotAdminController` | admin pages |
| `db/03_slots.sql`, `db/seed/03_slots.sql` | table (UNIQUE date+time) + today/tomorrow 11:00–14:00 |

## Important methods
- **`SlotGenerator.generate`** — `while (!start.plusMinutes(15).isAfter(to))`: add `[start, start+15)`; 11:00–14:00 = 12 slots.
- **`SlotService.generateForDate`** — from < to; saves only times that don't exist yet → returns the count.
- **`isBookable / findAvailable`** — start ≥ now + 15 min AND remaining > 0 (business rule 2).
- **`checkCapacityForUpdate`** — `lockSlot` (`SELECT id … FOR UPDATE`), then count active orders; full → `SlotFullException`.
- **`updateCapacity`** — not below the active orders. **`deleteSlot`** — only without any orders.
- **`JdbcSlotRepository.findByDate`** — `LEFT JOIN orders ON … AND o.status <> 'CANCELLED'`, `COUNT(o.id)`, `GROUP BY` slot.

## 10 examiner questions
1. **Explain the generator loop.** Start at `from`; add a slot while a whole slot still fits before `to`; move 15 minutes.
2. **How do you know how many places are left?** LEFT JOIN orders (not cancelled), COUNT, GROUP BY; remaining = capacity − used.
3. **Why LEFT JOIN?** Slots without orders must still appear (COUNT = 0).
4. **What does `SELECT … FOR UPDATE` protect against?** Two students taking the last place; the second waits and then sees it full (`ConcurrencyTest`).
5. **When is that lock released?** When the placeOrder transaction commits or rolls back.
6. **Why can't you delete a slot with orders?** The foreign key `orders.slot_id` would break; we check first.
7. **Why can't capacity go below the active orders?** The slot would be over-booked.
8. **Why `UNIQUE (slot_date, start_time)`?** Generating twice can't create duplicates.
9. **Why must orders be 15 minutes before the slot?** The kitchen needs time; `checkCutoff` enforces it on the server.
10. **Why does checkout offer tomorrow's slots too?** So students can pre-order in the evening for the next day.
