package com.campusbite.checkout;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import com.campusbite.slots.JdbcSlotRepository;
import com.campusbite.slots.PickupSlot;

/**
 * M5 Cart & Checkout (owner: Hananeh).
 * Tests the SQL of JdbcOrderRepository against H2. Uses the seed data of my teammates:
 * user 1 = Demo Student, menu items 1 (Chicken biryani) and 10 (Ayran), today's slots.
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({JdbcOrderRepository.class, JdbcSlotRepository.class})
class JdbcOrderRepositoryTest {

    @Autowired
    private JdbcOrderRepository orders;

    @Autowired
    private JdbcSlotRepository slots;

    private PickupSlot firstSlot;

    @BeforeEach
    void setUp() {
        firstSlot = slots.findByDate(LocalDate.now()).get(0);       // today 11:00 - 11:15
    }

    private Order newOrder(OrderStatus status, LocalDateTime createdAt) {
        Order order = new Order();
        order.setUserId(1L);
        order.setSlotId(firstSlot.getId());
        order.setStatus(status);
        order.setPickupCode("ABC234");
        order.setNote("No onions");
        order.setCreatedAt(createdAt);
        order.getItems().add(new OrderItem(1L, "Chicken biryani", 2, 5000));
        order.getItems().add(new OrderItem(10L, "Ayran", 1, 750));
        order.setTotalIqd(10750);
        return orders.save(order);
    }

    @Test
    void saveAndFindByIdWithJoinedNamesAndItems() {
        Order saved = newOrder(OrderStatus.PLACED, LocalDateTime.now());

        Order found = orders.findById(saved.getId()).get();
        assertThat(found.getUserName()).isEqualTo("Demo Student");
        assertThat(found.getSlotLabel()).isEqualTo("11:00 - 11:15");
        assertThat(found.getTotalIqd()).isEqualTo(10750);
        assertThat(found.getItems()).extracting("itemName").containsExactly("Chicken biryani", "Ayran");
        assertThat(found.getItems().get(0).getUnitPriceIqd()).isEqualTo(5000);
        assertThat(orders.findById(999L)).isEmpty();
    }

    @Test
    void findByIdForUpdateReturnsTheOrder() {
        Order saved = newOrder(OrderStatus.PLACED, LocalDateTime.now());

        assertThat(orders.findByIdForUpdate(saved.getId())).isPresent();
        assertThat(orders.findByIdForUpdate(999L)).isEmpty();
    }

    @Test
    void findByUserIsNewestFirstAndFindBySlotDate() {
        Order older = newOrder(OrderStatus.PLACED, LocalDateTime.now().minusHours(2));
        Order newer = newOrder(OrderStatus.PLACED, LocalDateTime.now());

        List<Order> mine = orders.findByUserId(1L);
        assertThat(mine).extracting("id").containsExactly(newer.getId(), older.getId());
        assertThat(orders.findBySlotDate(LocalDate.now())).hasSize(2);
        assertThat(orders.findBySlotDate(LocalDate.now().plusDays(1))).isEmpty();
    }

    @Test
    void slotCountsOnlyNotCancelledOrders() {
        Order first = newOrder(OrderStatus.PLACED, LocalDateTime.now());
        newOrder(OrderStatus.PLACED, LocalDateTime.now());

        orders.updateStatus(first.getId(), OrderStatus.CANCELLED);

        assertThat(orders.findById(first.getId()).get().getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(slots.findById(firstSlot.getId()).get().getUsed()).isEqualTo(1);
        assertThat(slots.countActiveOrders(firstSlot.getId())).isEqualTo(1);
        assertThat(slots.countAllOrders(firstSlot.getId())).isEqualTo(2);
    }

    @Test
    void hasCollectedItemOnlyAfterCollection() {
        Order order = newOrder(OrderStatus.READY, LocalDateTime.now());
        assertThat(orders.hasCollectedItem(1L, 1L)).isFalse();

        orders.updateStatus(order.getId(), OrderStatus.COLLECTED);

        assertThat(orders.hasCollectedItem(1L, 1L)).isTrue();
        assertThat(orders.hasCollectedItem(1L, 2L)).isFalse();    // item not in the order
        assertThat(orders.hasCollectedItem(2L, 1L)).isFalse();    // another user
    }
}
