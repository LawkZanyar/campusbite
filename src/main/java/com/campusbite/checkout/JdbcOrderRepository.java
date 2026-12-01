package com.campusbite.checkout;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

/**
 * M5 Cart & Checkout (owner: Hananeh).
 * Stores orders and order items in MySQL with JdbcTemplate ("mysql" and "test" profiles).
 * Reading an order JOINs users (student name) and pickup_slots (pickup time).
 */
@Repository
@Profile("!memory")
public class JdbcOrderRepository implements OrderRepository {

    private static final String ORDER_SELECT =
            "SELECT o.id, o.user_id, u.full_name AS user_name, o.slot_id, s.slot_date, s.start_time, "
            + "s.end_time, o.status, o.total_iqd, o.pickup_code, o.note, o.created_at "
            + "FROM orders o "
            + "JOIN users u ON u.id = o.user_id "
            + "JOIN pickup_slots s ON s.id = o.slot_id ";

    private static final String ITEM_SELECT =
            "SELECT oi.id, oi.order_id, oi.menu_item_id, m.name AS item_name, oi.quantity, oi.unit_price_iqd "
            + "FROM order_items oi JOIN menu_items m ON m.id = oi.menu_item_id "
            + "WHERE oi.order_id = ? ORDER BY oi.id";

    private final JdbcTemplate jdbcTemplate;

    /** Spring Boot creates the JdbcTemplate from the datasource settings. */
    public JdbcOrderRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 1. INSERT the order and read its new id from the KeyHolder (AUTO_INCREMENT)
     * 2. INSERT one order_items row per line, using that id
     * Called inside placeOrder's transaction, so both are saved together.
     */
    @Override
    public Order save(Order order) {
        String sql = "INSERT INTO orders (user_id, slot_id, status, total_iqd, pickup_code, note, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[] {"id"});
            ps.setLong(1, order.getUserId());
            ps.setLong(2, order.getSlotId());
            ps.setString(3, order.getStatus().name());
            ps.setInt(4, order.getTotalIqd());
            ps.setString(5, order.getPickupCode());
            ps.setString(6, order.getNote());
            ps.setTimestamp(7, Timestamp.valueOf(order.getCreatedAt()));
            return ps;
        }, keyHolder);
        order.setId(keyHolder.getKey().longValue());

        for (OrderItem item : order.getItems()) {
            item.setOrderId(order.getId());
            jdbcTemplate.update(
                    "INSERT INTO order_items (order_id, menu_item_id, quantity, unit_price_iqd) VALUES (?, ?, ?, ?)",
                    order.getId(), item.getMenuItemId(), item.getQuantity(), item.getUnitPriceIqd());
        }
        return order;
    }

    @Override
    public Optional<Order> findById(Long id) {
        List<Order> found = jdbcTemplate.query(ORDER_SELECT + "WHERE o.id = ?", this::mapOrder, id);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        Order order = found.get(0);
        loadItems(order);
        return Optional.of(order);
    }

    /**
     * First locks ONLY the order's row (SELECT ... FOR UPDATE), then reads it normally.
     * The lock lasts until the caller's transaction ends.
     */
    @Override
    public Optional<Order> findByIdForUpdate(Long id) {
        List<Long> locked = jdbcTemplate.queryForList("SELECT id FROM orders WHERE id = ? FOR UPDATE", Long.class, id);
        if (locked.isEmpty()) {
            return Optional.empty();
        }
        return findById(id);
    }

    @Override
    public List<Order> findByUserId(Long userId) {
        List<Order> orders = jdbcTemplate.query(
                ORDER_SELECT + "WHERE o.user_id = ? ORDER BY o.created_at DESC, o.id DESC", this::mapOrder, userId);
        for (Order order : orders) {
            loadItems(order);
        }
        return orders;
    }

    @Override
    public List<Order> findBySlotDate(LocalDate date) {
        List<Order> orders = jdbcTemplate.query(
                ORDER_SELECT + "WHERE s.slot_date = ? ORDER BY s.start_time, o.created_at, o.id",
                this::mapOrder, Date.valueOf(date));
        for (Order order : orders) {
            loadItems(order);
        }
        return orders;
    }

    @Override
    public void updateStatus(Long orderId, OrderStatus status) {
        jdbcTemplate.update("UPDATE orders SET status = ? WHERE id = ?", status.name(), orderId);
    }

    /** EXISTS is true as soon as one matching row is found (business rule 8 for reviews). */
    @Override
    public boolean hasCollectedItem(Long userId, Long menuItemId) {
        Boolean exists = jdbcTemplate.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM orders o JOIN order_items oi ON oi.order_id = o.id "
                + "WHERE o.user_id = ? AND oi.menu_item_id = ? AND o.status = 'COLLECTED')",
                Boolean.class, userId, menuItemId);
        return Boolean.TRUE.equals(exists);
    }

    /** Helper: reads the order_items rows of one order into order.getItems(). */
    private void loadItems(Order order) {
        List<OrderItem> items = jdbcTemplate.query(ITEM_SELECT, this::mapItem, order.getId());
        order.setItems(items);
    }

    /** RowMapper for one order row (items are loaded separately). */
    private Order mapOrder(ResultSet rs, int rowNum) throws SQLException {
        Order order = new Order();
        order.setId(rs.getLong("id"));
        order.setUserId(rs.getLong("user_id"));
        order.setUserName(rs.getString("user_name"));
        order.setSlotId(rs.getLong("slot_id"));
        LocalDate day = rs.getDate("slot_date").toLocalDate();
        order.setSlotStart(LocalDateTime.of(day, rs.getTime("start_time").toLocalTime()));
        order.setSlotEnd(LocalDateTime.of(day, rs.getTime("end_time").toLocalTime()));
        order.setStatus(OrderStatus.valueOf(rs.getString("status")));
        order.setTotalIqd(rs.getInt("total_iqd"));
        order.setPickupCode(rs.getString("pickup_code"));
        order.setNote(rs.getString("note"));
        order.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        return order;
    }

    /** RowMapper for one order_items row. */
    private OrderItem mapItem(ResultSet rs, int rowNum) throws SQLException {
        OrderItem item = new OrderItem();
        item.setId(rs.getLong("id"));
        item.setOrderId(rs.getLong("order_id"));
        item.setMenuItemId(rs.getLong("menu_item_id"));
        item.setItemName(rs.getString("item_name"));
        item.setQuantity(rs.getInt("quantity"));
        item.setUnitPriceIqd(rs.getInt("unit_price_iqd"));
        return item;
    }
}
