package com.campusbite.menu;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * M3/M4 (owner: Pasha).
 * Tests the SQL of JdbcMenuRepository against H2 (MySQL mode) loaded with
 * db/02_menu.sql and db/seed/02_menu.sql. Every test is rolled back afterwards.
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(JdbcMenuRepository.class)
class JdbcMenuRepositoryTest {

    @Autowired
    private JdbcMenuRepository repository;

    @Test
    void seedHasFourCategoriesAndSixteenItems() {
        assertThat(repository.findAllCategories()).extracting("name")
                .containsExactly("Hot meals", "Sandwiches", "Drinks", "Desserts");
        assertThat(repository.findAllItems()).hasSize(16);
        MenuItem biryani = repository.findById(1L).get();
        assertThat(biryani.getName()).isEqualTo("Chicken biryani");
        assertThat(biryani.getCategoryName()).isEqualTo("Hot meals");
        assertThat(repository.findById(4L).get().getStockLeft()).isNull();     // unlimited stays null
    }

    @Test
    void filtersByCategoryVegAndSearch() {
        assertThat(repository.findItems(3L, false, null)).hasSize(4);
        assertThat(repository.findItems(null, true, null)).allMatch(MenuItem::isVegetarian);
        List<MenuItem> found = repository.findItems(null, false, "CHICKEN");
        assertThat(found).extracting("name").containsExactly("Chicken biryani", "Chicken shawarma");
    }

    @Test
    void searchTreatsPercentAsNormalText() {
        assertThat(repository.findItems(null, false, "%")).isEmpty();
        assertThat(JdbcMenuRepository.escapeLike("50%_x!")).isEqualTo("50!%!_x!!");
    }

    @Test
    void saveUpdateAndDeleteAnItem() {
        MenuItem item = new MenuItem();
        item.setCategoryId(3L);
        item.setName("Mint lemonade");
        item.setPriceIqd(1500);
        item.setAvailable(true);
        MenuItem saved = repository.saveItem(item);
        assertThat(saved.getId()).isNotNull();
        Long id = saved.getId();

        saved.setPriceIqd(1750);
        saved.setDailyStock(12);
        saved.setStockLeft(12);
        repository.updateItem(saved);
        assertThat(repository.findById(id).get().getPriceIqd()).isEqualTo(1750);

        repository.deleteItem(id);
        assertThat(repository.findById(id)).isEmpty();
    }

    @Test
    void unavailableItemsAreHiddenFromThePublicMenuOnly() {
        MenuItem water = repository.findById(13L).get();
        water.setAvailable(false);
        repository.updateItem(water);

        assertThat(repository.findItems(3L, false, null)).hasSize(3);
        assertThat(repository.findAllItems()).hasSize(16);
    }

    @Test
    void decrementOnlyWhenEnoughStock() {
        assertThat(repository.decrementStock(16L, 4)).isEqualTo(1);        // Zalabia 10 -> 6
        assertThat(repository.decrementStock(16L, 7)).isEqualTo(0);        // only 6 left: refused
        assertThat(repository.findById(16L).get().getStockLeft()).isEqualTo(6);
        assertThat(repository.decrementStock(4L, 99)).isEqualTo(1);        // unlimited
        assertThat(repository.findById(4L).get().getStockLeft()).isNull();
    }

    @Test
    void restoreSetAndResetStock() {
        repository.decrementStock(1L, 5);
        repository.restoreStock(1L, 2);
        assertThat(repository.findById(1L).get().getStockLeft()).isEqualTo(27);

        repository.updateStockLeft(1L, 0);
        assertThat(repository.findById(1L).get().isSoldOut()).isTrue();

        repository.resetAllStock();
        assertThat(repository.findById(1L).get().getStockLeft()).isEqualTo(30);
    }

    @Test
    void categoryCrud() {
        Category saved = repository.saveCategory(new Category(null, "Salads", 5));
        assertThat(repository.countItemsInCategory(saved.getId())).isZero();
        assertThat(repository.countItemsInCategory(1L)).isEqualTo(5);

        saved.setName("Fresh salads");
        repository.updateCategory(saved);
        assertThat(repository.findCategoryById(saved.getId()).get().getName()).isEqualTo("Fresh salads");

        repository.deleteCategory(saved.getId());
        assertThat(repository.findCategoryById(saved.getId())).isEmpty();
    }
}
