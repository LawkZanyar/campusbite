package com.campusbite.kitchen;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import com.campusbite.checkout.OrderStatus;

/**
 * M7 Kitchen Order Board (owner: Fatemeh).
 * Stores the status history in the MySQL table order_status_history
 * ("mysql" and "test" profiles).
 */
@Repository
@Profile("!memory")
public class JdbcStatusHistoryRepository implements StatusHistoryRepository {

    private final JdbcTemplate jdbcTemplate;

    /** Spring Boot creates the JdbcTemplate from the datasource settings. */
    public JdbcStatusHistoryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** INSERT one row; from_status may be NULL (the first row of a new order). */
    @Override
    public void add(StatusChange change) {
        String sql = "INSERT INTO order_status_history (order_id, from_status, to_status, changed_by, changed_at) "
                + "VALUES (?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[] {"id"});
            ps.setLong(1, change.getOrderId());
            ps.setString(2, change.getFromStatus() == null ? null : change.getFromStatus().name());
            ps.setString(3, change.getToStatus().name());
            ps.setLong(4, change.getChangedBy());
            ps.setTimestamp(5, Timestamp.valueOf(change.getChangedAt()));
            return ps;
        }, keyHolder);
        change.setId(keyHolder.getKey().longValue());
    }

    /** The history of one order, oldest first, with the name of who made each change (JOIN users). */
    @Override
    public List<StatusChange> findByOrder(Long orderId) {
        return jdbcTemplate.query(
                "SELECT h.id, h.order_id, h.from_status, h.to_status, h.changed_by, "
                + "u.full_name AS changed_by_name, h.changed_at "
                + "FROM order_status_history h JOIN users u ON u.id = h.changed_by "
                + "WHERE h.order_id = ? ORDER BY h.changed_at, h.id",
                this::mapChange, orderId);
    }

    /** RowMapper for one history row. */
    private StatusChange mapChange(ResultSet rs, int rowNum) throws SQLException {
        StatusChange change = new StatusChange();
        change.setId(rs.getLong("id"));
        change.setOrderId(rs.getLong("order_id"));
        String from = rs.getString("from_status");
        change.setFromStatus(from == null ? null : OrderStatus.valueOf(from));
        change.setToStatus(OrderStatus.valueOf(rs.getString("to_status")));
        change.setChangedBy(rs.getLong("changed_by"));
        change.setChangedByName(rs.getString("changed_by_name"));
        change.setChangedAt(rs.getTimestamp("changed_at").toLocalDateTime());
        return change;
    }
}
