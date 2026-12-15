package com.campusbite.menu;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

/**
 * M3 Menu Catalogue (owner: Pasha).
 * Reads and writes the reviews table with JdbcTemplate. Reviews arrived after the
 * switch to MySQL, so there is only this JDBC version (no interface, no in-memory copy).
 */
@Repository
public class ReviewRepository {

    private static final String SELECT =
            "SELECT r.id, r.menu_item_id, m.name AS item_name, r.user_id, u.full_name AS user_name, "
            + "r.rating, r.comment, r.created_at, r.updated_at "
            + "FROM reviews r "
            + "JOIN users u ON u.id = r.user_id "
            + "JOIN menu_items m ON m.id = r.menu_item_id ";

    private final JdbcTemplate jdbcTemplate;

    /** Spring Boot creates the JdbcTemplate from the datasource settings. */
    public ReviewRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** Reviews of one item, newest (last edited) first, with the reviewer's name. */
    public List<Review> findByItem(Long itemId) {
        return jdbcTemplate.query(SELECT + "WHERE r.menu_item_id = ? ORDER BY r.updated_at DESC, r.id DESC",
                this::mapReview, itemId);
    }

    /** One student's reviews with the item names, newest first. */
    public List<Review> findByUser(Long userId) {
        return jdbcTemplate.query(SELECT + "WHERE r.user_id = ? ORDER BY r.updated_at DESC, r.id DESC",
                this::mapReview, userId);
    }

    /** The review of this student for this item (there is at most one: UNIQUE in the table). */
    public Optional<Review> findByItemAndUser(Long itemId, Long userId) {
        List<Review> found = jdbcTemplate.query(SELECT + "WHERE r.menu_item_id = ? AND r.user_id = ?",
                this::mapReview, itemId, userId);
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    /** INSERT a new review and set its generated id. */
    public void insert(Review review) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO reviews (menu_item_id, user_id, rating, comment) VALUES (?, ?, ?, ?)",
                    new String[] {"id"});
            ps.setLong(1, review.getMenuItemId());
            ps.setLong(2, review.getUserId());
            ps.setInt(3, review.getRating());
            ps.setString(4, review.getComment());
            return ps;
        }, keyHolder);
        review.setId(keyHolder.getKey().longValue());
    }

    /** Changes rating and comment of the student's own review. */
    public void update(Review review) {
        jdbcTemplate.update(
                "UPDATE reviews SET rating = ?, comment = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ? AND user_id = ?",
                review.getRating(), review.getComment(), review.getId(), review.getUserId());
    }

    /**
     * Deletes a review ONLY if it belongs to this user ("AND user_id = ?").
     *
     * @return rows deleted: 1 = done, 0 = not found or somebody else's review
     */
    public int deleteOwn(Long reviewId, Long userId) {
        return jdbcTemplate.update("DELETE FROM reviews WHERE id = ? AND user_id = ?", reviewId, userId);
    }

    /** Number of reviews and average rating of one item. AVG is NULL without reviews -> 0. */
    public RatingSummary summaryForItem(Long itemId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) AS review_count, AVG(rating) AS average FROM reviews WHERE menu_item_id = ?",
                (rs, rowNum) -> new RatingSummary(rs.getInt("review_count"), rs.getDouble("average")),
                itemId);
    }

    /** RowMapper for one review row. */
    private Review mapReview(ResultSet rs, int rowNum) throws SQLException {
        Review review = new Review();
        review.setId(rs.getLong("id"));
        review.setMenuItemId(rs.getLong("menu_item_id"));
        review.setItemName(rs.getString("item_name"));
        review.setUserId(rs.getLong("user_id"));
        review.setUserName(rs.getString("user_name"));
        review.setRating(rs.getInt("rating"));
        review.setComment(rs.getString("comment"));
        review.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        review.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
        return review;
    }
}
