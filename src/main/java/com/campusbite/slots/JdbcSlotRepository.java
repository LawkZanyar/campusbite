package com.campusbite.slots;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

/**
 * M6 Pickup Slots (owner: Hananeh).
 * Stores pickup slots in MySQL with JdbcTemplate ("mysql" and "test" profiles).
 */
@Repository
@Profile("!memory")
public class JdbcSlotRepository implements SlotRepository {

    /**
     * Slot columns + "used" = how many NOT cancelled orders the slot has.
     * LEFT JOIN keeps slots that have no orders at all (COUNT(o.id) is then 0);
     * the status condition is in the ON part so it does not remove those slots.
     */
    private static final String SLOT_SELECT =
            "SELECT s.id, s.slot_date, s.start_time, s.end_time, s.capacity, COUNT(o.id) AS used "
            + "FROM pickup_slots s LEFT JOIN orders o ON o.slot_id = s.id AND o.status <> 'CANCELLED' ";
    private static final String SLOT_GROUP =
            " GROUP BY s.id, s.slot_date, s.start_time, s.end_time, s.capacity";

    private final JdbcTemplate jdbcTemplate;

    /** Spring Boot creates the JdbcTemplate from the datasource settings. */
    public JdbcSlotRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<PickupSlot> findByDate(LocalDate date) {
        return jdbcTemplate.query(SLOT_SELECT + "WHERE s.slot_date = ?" + SLOT_GROUP + " ORDER BY s.start_time",
                this::mapSlot, Date.valueOf(date));
    }

    @Override
    public Optional<PickupSlot> findById(Long id) {
        List<PickupSlot> found = jdbcTemplate.query(SLOT_SELECT + "WHERE s.id = ?" + SLOT_GROUP, this::mapSlot, id);
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    @Override
    public boolean exists(LocalDate date, LocalTime start) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pickup_slots WHERE slot_date = ? AND start_time = ?",
                Integer.class, Date.valueOf(date), Time.valueOf(start));
        return count != null && count > 0;
    }

    @Override
    public PickupSlot save(PickupSlot slot) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO pickup_slots (slot_date, start_time, end_time, capacity) VALUES (?, ?, ?, ?)",
                    new String[] {"id"});
            ps.setDate(1, Date.valueOf(slot.getDate()));
            ps.setTime(2, Time.valueOf(slot.getStart()));
            ps.setTime(3, Time.valueOf(slot.getEnd()));
            ps.setInt(4, slot.getCapacity());
            return ps;
        }, keyHolder);
        slot.setId(keyHolder.getKey().longValue());
        return slot;
    }

    @Override
    public void updateCapacity(Long slotId, int capacity) {
        jdbcTemplate.update("UPDATE pickup_slots SET capacity = ? WHERE id = ?", capacity, slotId);
    }

    @Override
    public void delete(Long slotId) {
        jdbcTemplate.update("DELETE FROM pickup_slots WHERE id = ?", slotId);
    }

    @Override
    public int countActiveOrders(Long slotId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM orders WHERE slot_id = ? AND status <> 'CANCELLED'", Integer.class, slotId);
        return count == null ? 0 : count;
    }

    @Override
    public int countAllOrders(Long slotId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM orders WHERE slot_id = ?", Integer.class, slotId);
        return count == null ? 0 : count;
    }

    /**
     * SELECT ... FOR UPDATE locks this slot's row until the surrounding transaction
     * (placeOrder) commits or rolls back. A second checkout for the same slot waits here,
     * and when it continues it counts the first order too.
     */
    @Override
    public void lockSlot(Long slotId) {
        jdbcTemplate.queryForList("SELECT id FROM pickup_slots WHERE id = ? FOR UPDATE", Long.class, slotId);
    }

    /** RowMapper for one slot row (with the "used" count). */
    private PickupSlot mapSlot(ResultSet rs, int rowNum) throws SQLException {
        PickupSlot slot = new PickupSlot();
        slot.setId(rs.getLong("id"));
        slot.setDate(rs.getDate("slot_date").toLocalDate());
        slot.setStart(rs.getTime("start_time").toLocalTime());
        slot.setEnd(rs.getTime("end_time").toLocalTime());
        slot.setCapacity(rs.getInt("capacity"));
        slot.setUsed(rs.getInt("used"));
        return slot;
    }
}
