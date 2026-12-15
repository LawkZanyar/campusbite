package com.campusbite.checkout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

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
import com.campusbite.common.BusinessException;
import com.campusbite.menu.MenuItem;
import com.campusbite.menu.MenuRepository;
import com.campusbite.menuadmin.OutOfStockException;
import com.campusbite.slots.PickupSlot;
import com.campusbite.slots.SlotFullException;
import com.campusbite.slots.SlotRepository;
import com.campusbite.users.Role;

/**
 * M5 Cart & Checkout (owner: Hananeh).
 * placeOrder against the H2 database with REAL transactions (whole app, profile "test").
 * This class is NOT @Transactional, so a failed placeOrder really rolls back and we can
 * check that nothing was saved. A fixed clock (today 09:00) makes today's seed slots
 * (11:00-14:00) bookable at any time of day. @DirtiesContext throws this database away
 * after the class, so the saved orders don't affect other test classes.
 */
@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class CheckoutTransactionTest {

    /** Replaces the real clock with "today at 09:00" for this test class only. */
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
    private OrderRepository orderRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final SessionUser student = new SessionUser(1L, "Demo Student", "student@campusbite.test", Role.STUDENT);

    private Long todaySlot(int index) {
        return slotRepository.findByDate(LocalDate.now()).get(index).getId();
    }

    private CheckoutForm form(Long slotId) {
        CheckoutForm form = new CheckoutForm();
        form.setSlotId(slotId);
        return form;
    }

    private int count(String table) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }

    private Integer stockLeft(long itemId) {
        return menuRepository.findById(itemId).get().getStockLeft();
    }

    @Test
    void totalUsesDatabasePricesEvenIfTheCartPriceWasChanged() {
        MenuItem cheatedBiryani = menuRepository.findById(1L).get();
        cheatedBiryani.setPriceIqd(1);                       // only in this Java object, not in the DB
        Cart cart = new Cart();
        cart.add(cheatedBiryani, 2);

        Long id = checkoutService.placeOrder(student, cart, form(todaySlot(0)));

        Order order = orderRepository.findById(id).get();
        assertThat(order.getTotalIqd()).isEqualTo(2 * 5000);
        assertThat(order.getItems().get(0).getUnitPriceIqd()).isEqualTo(5000);
        assertThat(order.getPickupCode()).hasSize(6);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT to_status FROM order_status_history WHERE order_id = ?", String.class, id)).isEqualTo("PLACED");
    }

    @Test
    void outOfStockOnTheSecondLineRollsBackEverything() {
        menuRepository.updateStockLeft(16L, 1);              // only 1 Zalabia left
        Integer biryaniBefore = stockLeft(1L);
        int ordersBefore = count("orders");
        int linesBefore = count("order_items");
        Cart cart = new Cart();
        cart.add(menuRepository.findById(1L).get(), 2);      // line 1: fine, stock is taken first...
        cart.add(menuRepository.findById(16L).get(), 2);     // line 2: not enough -> exception

        assertThatThrownBy(() -> checkoutService.placeOrder(student, cart, form(todaySlot(1))))
                .isInstanceOf(OutOfStockException.class);

        assertThat(stockLeft(1L)).isEqualTo(biryaniBefore);  // ...but rolled back
        assertThat(stockLeft(16L)).isEqualTo(1);
        assertThat(count("orders")).isEqualTo(ordersBefore);
        assertThat(count("order_items")).isEqualTo(linesBefore);
    }

    @Test
    void fullSlotIsRejected() {
        Long slotId = todaySlot(2);
        slotRepository.updateCapacity(slotId, 1);
        Cart cart = new Cart();
        cart.add(menuRepository.findById(10L).get(), 1);
        checkoutService.placeOrder(student, cart, form(slotId));      // takes the only place

        assertThatThrownBy(() -> checkoutService.placeOrder(student, cart, form(slotId)))
                .isInstanceOf(SlotFullException.class);
    }

    @Test
    void slotStartingInLessThan15MinutesIsRejected() {
        PickupSlot early = slotRepository.save(
                new PickupSlot(LocalDate.now(), LocalTime.of(9, 10), LocalTime.of(9, 25), 20));
        Cart cart = new Cart();
        cart.add(menuRepository.findById(10L).get(), 1);

        assertThatThrownBy(() -> checkoutService.placeOrder(student, cart, form(early.getId())))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("15 minutes");
    }
}
