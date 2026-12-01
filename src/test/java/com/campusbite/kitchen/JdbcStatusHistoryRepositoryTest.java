package com.campusbite.kitchen;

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

import com.campusbite.checkout.JdbcOrderRepository;
import com.campusbite.checkout.Order;
import com.campusbite.checkout.OrderItem;
import com.campusbite.checkout.OrderStatus;
import com.campusbite.slots.JdbcSlotRepository;

/**
 * M7 Kitchen Order Board (owner: Fatemeh).
 * Tests JdbcStatusHistoryRepository against H2. A history row needs a real order, so we
 * create one with Hananeh's JdbcOrderRepository (seed: user 1 student, user 2 kitchen).
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({JdbcStatusHistoryRepository.class, JdbcOrderRepository.class, JdbcSlotRepository.class})
class JdbcStatusHistoryRepositoryTest {

    @Autowired
    private JdbcStatusHistoryRepository history;

    @Autowired
    private JdbcOrderRepository orders;

    @Autowired
    private JdbcSlotRepository slots;

    private Long orderId;

    @BeforeEach
    void createOrder() {
        Order order = new Order();
        order.setUserId(1L);
        order.setSlotId(slots.findByDate(LocalDate.now()).get(0).getId());
        order.setStatus(OrderStatus.PLACED);
        order.setPickupCode("XYZ789");
        order.setCreatedAt(LocalDateTime.now());
        order.getItems().add(new OrderItem(4L, "Lentil soup", 1, 1500));
        order.setTotalIqd(1500);
        orderId = orders.save(order).getId();
    }

    @Test
    void addAndReadBackOldestFirstWithNames() {
        LocalDateTime start = LocalDateTime.now().withNano(0);
        history.add(new StatusChange(orderId, null, OrderStatus.PLACED, 1L, start));
        history.add(new StatusChange(orderId, OrderStatus.PLACED, OrderStatus.PREPARING, 2L, start.plusMinutes(3)));

        List<StatusChange> rows = history.findByOrder(orderId);

        assertThat(rows).hasSize(2);
        assertThat(rows.get(0).getFromStatus()).isNull();
        assertThat(rows.get(0).getChangedByName()).isEqualTo("Demo Student");
        assertThat(rows.get(1).getToStatus()).isEqualTo(OrderStatus.PREPARING);
        assertThat(rows.get(1).getChangedByName()).isEqualTo("Demo Kitchen");
        assertThat(rows.get(1).getId()).isNotNull();
    }

    @Test
    void otherOrdersHaveNoHistory() {
        assertThat(history.findByOrder(999L)).isEmpty();
    }
}
