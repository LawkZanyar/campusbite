package com.campusbite.users;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

/**
 * M2 User & Role Administration (owner: Lawk).
 * Stores users in the MySQL table "users" with JdbcTemplate.
 * Active in every profile except "memory" (so in "mysql" and in the tests' "test" profile).
 * Every value goes into the SQL as a ? parameter, never glued into the text,
 * so input like ' OR 1=1 -- cannot change the query (no SQL injection).
 */
@Repository
@Profile("!memory")
public class JdbcUserRepository implements UserRepository {

    private static final String COLUMNS = "id, full_name, email, password_hash, role, active, created_at";

    private final JdbcTemplate jdbcTemplate;

    /** Spring Boot creates the JdbcTemplate from the datasource settings. */
    public JdbcUserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<User> findByEmail(String email) {
        List<User> found = jdbcTemplate.query(
                "SELECT " + COLUMNS + " FROM users WHERE email = ?", this::mapUser, email.toLowerCase());
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    @Override
    public Optional<User> findById(Long id) {
        List<User> found = jdbcTemplate.query(
                "SELECT " + COLUMNS + " FROM users WHERE id = ?", this::mapUser, id);
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    @Override
    public List<User> findAll(String search) {
        String order = " ORDER BY CASE role WHEN 'STUDENT' THEN 1 WHEN 'KITCHEN' THEN 2 ELSE 3 END, full_name";
        if (search == null || search.isBlank()) {
            return jdbcTemplate.query("SELECT " + COLUMNS + " FROM users" + order, this::mapUser);
        }
        String pattern = "%" + search.trim().toLowerCase() + "%";
        return jdbcTemplate.query(
                "SELECT " + COLUMNS + " FROM users WHERE LOWER(full_name) LIKE ? OR LOWER(email) LIKE ?" + order,
                this::mapUser, pattern, pattern);
    }

    /** INSERT, then read the id MySQL generated (AUTO_INCREMENT) from the KeyHolder. */
    @Override
    public User save(User user) {
        if (user.getCreatedAt() == null) {
            user.setCreatedAt(LocalDateTime.now());
        }
        String sql = "INSERT INTO users (full_name, email, password_hash, role, active, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[] {"id"});
            ps.setString(1, user.getFullName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getRole().name());
            ps.setBoolean(5, user.isActive());
            ps.setTimestamp(6, Timestamp.valueOf(user.getCreatedAt()));
            return ps;
        }, keyHolder);
        user.setId(keyHolder.getKey().longValue());
        return user;
    }

    @Override
    public void update(User user) {
        jdbcTemplate.update(
                "UPDATE users SET full_name = ?, email = ?, password_hash = ?, role = ?, active = ? WHERE id = ?",
                user.getFullName(), user.getEmail(), user.getPasswordHash(), user.getRole().name(),
                user.isActive(), user.getId());
    }

    @Override
    public int countActiveAdmins() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE role = 'ADMIN' AND active = TRUE", Integer.class);
        return count == null ? 0 : count;
    }

    /** RowMapper: copies ONE row of the ResultSet into a new User object. */
    private User mapUser(ResultSet rs, int rowNum) throws SQLException {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setFullName(rs.getString("full_name"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setRole(Role.valueOf(rs.getString("role")));
        user.setActive(rs.getBoolean("active"));
        user.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        return user;
    }
}
