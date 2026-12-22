package com.campusbite.menu;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

/**
 * M3/M4 (owner: Pasha).
 * Stores categories and menu items in MySQL with JdbcTemplate ("mysql" and "test" profiles).
 * All user input is passed as ? parameters; the SQL text itself is only built from
 * fixed strings written in this class.
 */
@Repository
@Profile("!memory")
public class JdbcMenuRepository implements MenuRepository {

    /**
     * Item columns, the category name from a JOIN, and the review count and average rating
     * from two small subqueries on my reviews table (used for stars and sorting).
     */
    private static final String ITEM_SELECT =
            "SELECT i.id, i.category_id, c.name AS category_name, i.name, i.description, i.price_iqd, "
            + "i.image_url, i.vegetarian, i.available, i.daily_stock, i.stock_left, "
            + "(SELECT COUNT(*) FROM reviews r WHERE r.menu_item_id = i.id) AS review_count, "
            + "(SELECT AVG(r.rating) FROM reviews r WHERE r.menu_item_id = i.id) AS avg_rating "
            + "FROM menu_items i JOIN categories c ON c.id = i.category_id";
    private static final String ITEM_ORDER = " ORDER BY c.sort_order, c.name, i.name";

    private final JdbcTemplate jdbcTemplate;

    /** Spring Boot creates the JdbcTemplate from the datasource settings. */
    public JdbcMenuRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // ---------- categories ----------

    @Override
    public List<Category> findAllCategories() {
        return jdbcTemplate.query("SELECT id, name, sort_order FROM categories ORDER BY sort_order, name",
                this::mapCategory);
    }

    @Override
    public Optional<Category> findCategoryById(Long id) {
        List<Category> found = jdbcTemplate.query(
                "SELECT id, name, sort_order FROM categories WHERE id = ?", this::mapCategory, id);
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    @Override
    public Category saveCategory(Category category) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO categories (name, sort_order) VALUES (?, ?)", new String[] {"id"});
            ps.setString(1, category.getName());
            ps.setInt(2, category.getSortOrder());
            return ps;
        }, keyHolder);
        category.setId(keyHolder.getKey().longValue());
        return category;
    }

    @Override
    public void updateCategory(Category category) {
        jdbcTemplate.update("UPDATE categories SET name = ?, sort_order = ? WHERE id = ?",
                category.getName(), category.getSortOrder(), category.getId());
    }

    @Override
    public void deleteCategory(Long id) {
        jdbcTemplate.update("DELETE FROM categories WHERE id = ?", id);
    }

    @Override
    public int countItemsInCategory(Long categoryId) {
        return count("SELECT COUNT(*) FROM menu_items WHERE category_id = ?", categoryId);
    }

    // ---------- menu items ----------

    /**
     * The WHERE part is built only from fixed strings; the user's values go into a
     * parameter list. In the search text, % and _ are escaped with ! so they are
     * searched literally ("50%" finds "50%", not everything starting with 50).
     */
    @Override
    public List<MenuItem> findItems(Long categoryId, boolean vegOnly, String search) {
        StringBuilder sql = new StringBuilder(ITEM_SELECT).append(" WHERE i.available = TRUE");
        List<Object> params = new ArrayList<>();
        if (categoryId != null) {
            sql.append(" AND i.category_id = ?");
            params.add(categoryId);
        }
        if (vegOnly) {
            sql.append(" AND i.vegetarian = TRUE");
        }
        if (search != null && !search.isBlank()) {
            sql.append(" AND (LOWER(i.name) LIKE ? ESCAPE '!' OR LOWER(i.description) LIKE ? ESCAPE '!')");
            String pattern = "%" + escapeLike(search.trim().toLowerCase()) + "%";
            params.add(pattern);
            params.add(pattern);
        }
        sql.append(ITEM_ORDER);
        return jdbcTemplate.query(sql.toString(), this::mapItem, params.toArray());
    }

    @Override
    public List<MenuItem> findAllItems() {
        return jdbcTemplate.query(ITEM_SELECT + ITEM_ORDER, this::mapItem);
    }

    @Override
    public Optional<MenuItem> findById(Long id) {
        List<MenuItem> found = jdbcTemplate.query(ITEM_SELECT + " WHERE i.id = ?", this::mapItem, id);
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    @Override
    public MenuItem saveItem(MenuItem item) {
        String sql = "INSERT INTO menu_items (category_id, name, description, price_iqd, image_url, "
                + "vegetarian, available, daily_stock, stock_left) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[] {"id"});
            ps.setLong(1, item.getCategoryId());
            ps.setString(2, item.getName());
            ps.setString(3, item.getDescription());
            ps.setInt(4, item.getPriceIqd());
            ps.setString(5, item.getImageUrl());
            ps.setBoolean(6, item.isVegetarian());
            ps.setBoolean(7, item.isAvailable());
            ps.setObject(8, item.getDailyStock(), Types.INTEGER);   // setObject because it may be null
            ps.setObject(9, item.getStockLeft(), Types.INTEGER);
            return ps;
        }, keyHolder);
        item.setId(keyHolder.getKey().longValue());
        return item;
    }

    @Override
    public void updateItem(MenuItem item) {
        jdbcTemplate.update("UPDATE menu_items SET category_id = ?, name = ?, description = ?, price_iqd = ?, "
                        + "image_url = ?, vegetarian = ?, available = ?, daily_stock = ?, stock_left = ? WHERE id = ?",
                item.getCategoryId(), item.getName(), item.getDescription(), item.getPriceIqd(),
                item.getImageUrl(), item.isVegetarian(), item.isAvailable(), item.getDailyStock(),
                item.getStockLeft(), item.getId());
    }

    @Override
    public void deleteItem(Long id) {
        jdbcTemplate.update("DELETE FROM menu_items WHERE id = ?", id);
    }

    @Override
    public int countOrderLines(Long itemId) {
        return count("SELECT COUNT(*) FROM order_items WHERE menu_item_id = ?", itemId);
    }

    // ---------- today's stock ----------

    /**
     * ONE statement that checks and changes the stock at the same time. The WHERE only
     * matches when there is enough left (or the stock is unlimited = NULL), so two orders
     * for the last portion can never both succeed: the second one changes 0 rows.
     */
    @Override
    public int decrementStock(Long itemId, int qty) {
        return jdbcTemplate.update(
                "UPDATE menu_items SET stock_left = stock_left - ? "
                + "WHERE id = ? AND (stock_left IS NULL OR stock_left >= ?)",
                qty, itemId, qty);
    }

    @Override
    public void restoreStock(Long itemId, int qty) {
        jdbcTemplate.update(
                "UPDATE menu_items SET stock_left = stock_left + ? WHERE id = ? AND stock_left IS NOT NULL",
                qty, itemId);
    }

    @Override
    public void updateStockLeft(Long itemId, Integer stockLeft) {
        jdbcTemplate.update("UPDATE menu_items SET stock_left = ? WHERE id = ?", stockLeft, itemId);
    }

    @Override
    public void resetAllStock() {
        jdbcTemplate.update("UPDATE menu_items SET stock_left = daily_stock");
    }

    // ---------- helpers ----------

    /** Runs a SELECT COUNT(*) query with one parameter. */
    private int count(String sql, Long id) {
        Integer result = jdbcTemplate.queryForObject(sql, Integer.class, id);
        return result == null ? 0 : result;
    }

    /** Puts ! before !, % and _ so LIKE treats them as normal characters. */
    static String escapeLike(String text) {
        return text.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    private Category mapCategory(ResultSet rs, int rowNum) throws SQLException {
        return new Category(rs.getLong("id"), rs.getString("name"), rs.getInt("sort_order"));
    }

    /** RowMapper for one menu item row. getObject(..., Integer.class) keeps NULL as null. */
    private MenuItem mapItem(ResultSet rs, int rowNum) throws SQLException {
        MenuItem item = new MenuItem();
        item.setId(rs.getLong("id"));
        item.setCategoryId(rs.getLong("category_id"));
        item.setCategoryName(rs.getString("category_name"));
        item.setName(rs.getString("name"));
        item.setDescription(rs.getString("description"));
        item.setPriceIqd(rs.getInt("price_iqd"));
        item.setImageUrl(rs.getString("image_url"));
        item.setVegetarian(rs.getBoolean("vegetarian"));
        item.setAvailable(rs.getBoolean("available"));
        item.setDailyStock(rs.getObject("daily_stock", Integer.class));
        item.setStockLeft(rs.getObject("stock_left", Integer.class));
        item.setReviewCount(rs.getInt("review_count"));
        item.setAverageRating(rs.getDouble("avg_rating"));      // NULL (no reviews) -> 0
        return item;
    }
}
