package com.campusbite.checkout;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import com.campusbite.auth.SessionUser;
import com.campusbite.menu.MenuRepository;
import com.campusbite.slots.PickupSlot;
import com.campusbite.slots.SlotRepository;
import com.campusbite.users.Role;

/**
 * M5/M6 (owner: Hananeh).
 * Two students press "Place order" at the SAME moment:
 *  1. for the LAST portion of an item  -> exactly one order succeeds, stock ends at 0
 *  2. for the LAST place in a slot     -> exactly one order succeeds, the slot has 1 order
 * Two threads start together thanks to a CountDownLatch. Each placeOrder runs in its own
 * real transaction (this class is NOT @Transactional), like two real requests.
 * Why it is safe:
 *  - stock: UPDATE ... WHERE stock_left >= ? is one atomic statement; the database locks the
 *    row, so the second UPDATE sees 0 left and changes 0 rows -> OutOfStockException.
 *  - slot: SELECT ... FOR UPDATE locks the slot row until the first transaction commits; the
 *    second one waits, then counts 1 order and throws SlotFullException.
 */
@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ConcurrencyTest {

    /** "Now" is today 09:00, so today's 11:00-14:00 slots are bookable whenever the test runs. */
    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock fixedClock() {
            ZoneId zone = ZoneId.systemDefault();
            return Clock.fixed(LocalDate.now().atTime(9, 0).atZone(zone).toInstant(), zone);
        }
    }

    @Autowired
    private CheckoutService checkoutService;

    @Autowired
    private MenuRepository menuRepository;

    @Autowired
    private SlotRepository slotRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final SessionUser student = new SessionUser(1L, "Demo Student", "student@campusbite.test", Role.STUDENT);

    /** Runs the same placeOrder in 2 threads at once and returns how many succeeded. */
    private int placeTwoOrdersAtOnce(long itemId, Long slotId) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch startSignal = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            results.add(pool.submit(() -> {
                Cart cart = new Cart();
                cart.add(menuRepository.findById(itemId).get(), 1);
                CheckoutForm form = new CheckoutForm();
                form.setSlotId(slotId);
                startSignal.await();                     // both threads wait here ...
                try {
                    checkoutService.placeOrder(student, cart, form);
                    return true;
                } catch (RuntimeException ex) {          // out of stock, slot full (or a lock timeout)
                    return false;
                }
            }));
        }
        startSignal.countDown();                         // ... and start at the same moment
        int successes = 0;
        for (Future<Boolean> result : results) {
            if (result.get(30, TimeUnit.SECONDS)) {
                successes++;
            }
        }
        pool.shutdown();
        return successes;
    }

    @Test
    void lastPortionCanOnlyBeSoldOnce() throws Exception {
        menuRepository.updateStockLeft(16L, 1);         // 1 Zalabia left
        Long slotId = slotRepository.findByDate(LocalDate.now()).get(3).getId();

        int successes = placeTwoOrdersAtOnce(16L, slotId);

        assertThat(successes).isEqualTo(1);
        assertThat(menuRepository.findById(16L).get().getStockLeft()).isZero();
    }

    @Test
    void lastPlaceInASlotCanOnlyBeTakenOnce() throws Exception {
        PickupSlot slot = slotRepository.save(
                new PickupSlot(LocalDate.now(), LocalTime.of(15, 0), LocalTime.of(15, 15), 1));

        int successes = placeTwoOrdersAtOnce(4L, slot.getId());     // lentil soup: unlimited stock

        assertThat(successes).isEqualTo(1);
        Integer ordersInSlot = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM orders WHERE slot_id = ?", Integer.class, slot.getId());
        assertThat(ordersInSlot).isEqualTo(1);
    }
}
