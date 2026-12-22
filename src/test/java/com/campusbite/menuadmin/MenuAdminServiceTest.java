package com.campusbite.menuadmin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.campusbite.common.BusinessException;
import com.campusbite.common.NotFoundException;
import com.campusbite.menu.Category;
import com.campusbite.menu.InMemoryMenuRepository;
import com.campusbite.menu.MenuItem;

/**
 * M4 Menu & Stock Management (owner: Pasha).
 * Unit tests for creating, editing and deleting items (in-memory, no Spring).
 */
class MenuAdminServiceTest {

    private InMemoryMenuRepository repository;
    private MenuAdminService service;

    @TempDir
    Path photoFolder;

    @BeforeEach
    void setUp() {
        repository = new InMemoryMenuRepository();
        service = new MenuAdminService(repository, new ImageStorage(photoFolder.toString()));
    }

    private ItemForm form(String name, int price, long categoryId, Integer dailyStock) {
        ItemForm form = new ItemForm();
        form.setName(name);
        form.setDescription("Test item");
        form.setPriceIqd(price);
        form.setCategoryId(categoryId);
        form.setAvailable(true);
        form.setDailyStock(dailyStock);
        return form;
    }

    @Test
    void createItemStartsWithFullStock() {
        MenuItem item = service.createItem(form("Tea with milk", 750, 3L, 40));

        assertThat(item.getId()).isEqualTo(17L);
        assertThat(item.getStockLeft()).isEqualTo(40);
        assertThat(service.listItems()).hasSize(17);
    }

    @Test
    void createItemWithUnknownCategoryFails() {
        assertThatThrownBy(() -> service.createItem(form("Ghost", 1000, 99L, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("valid category");
    }

    @Test
    void editFormIsFilledFromTheItem() {
        ItemForm edit = service.getItemForm(1L);

        assertThat(edit.getName()).isEqualTo("Chicken biryani");
        assertThat(edit.getPriceIqd()).isEqualTo(5000);
        assertThat(edit.getDailyStock()).isEqualTo(30);
    }

    @Test
    void updateResetsTodaysStockOnlyWhenDailyStockChanges() {
        repository.decrementStock(1L, 5);                    // 30 -> 25 left

        ItemForm sameStock = service.getItemForm(1L);
        sameStock.setPriceIqd(5500);
        service.updateItem(1L, sameStock);
        assertThat(repository.findById(1L).get().getStockLeft()).isEqualTo(25);

        ItemForm newStock = service.getItemForm(1L);
        newStock.setDailyStock(50);
        service.updateItem(1L, newStock);
        assertThat(repository.findById(1L).get().getStockLeft()).isEqualTo(50);
        assertThat(repository.findById(1L).get().getPriceIqd()).isEqualTo(5500);
    }

    @Test
    void deleteRemovesTheItem() {
        service.deleteItem(13L);

        assertThatThrownBy(() -> service.getItemForm(13L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void createItemWithAPhotoStoresItsAddress() {
        ItemForm form = form("Mint lemonade", 1500, 3L, null);
        form.setImage(new org.springframework.mock.web.MockMultipartFile("image", "x.png", "image/png", new byte[] {1}));

        MenuItem item = service.createItem(form);

        assertThat(item.getImageUrl()).startsWith("/images/");
        assertThat(service.getItemForm(item.getId()).getCurrentImageUrl()).isEqualTo(item.getImageUrl());
    }

    // ---------- categories ----------

    private CategoryForm category(String name, int sortOrder) {
        CategoryForm form = new CategoryForm();
        form.setName(name);
        form.setSortOrder(sortOrder);
        return form;
    }

    @Test
    void createCategoryWithUniqueName() {
        Category salads = service.createCategory(category(" Salads ", 5));

        assertThat(salads.getName()).isEqualTo("Salads");
        assertThat(service.listCategories()).hasSize(5);
    }

    @Test
    void categoryNamesMustBeUniqueIgnoringCase() {
        assertThatThrownBy(() -> service.createCategory(category("DRINKS", 9)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already exists");
        assertThatThrownBy(() -> service.renameCategory(1L, category("drinks", 1)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void renameKeepsTheSameNameAllowed() {
        service.renameCategory(1L, category("Hot meals", 7));

        assertThat(service.listCategories().get(3).getName()).isEqualTo("Hot meals");   // now last (7)
    }

    @Test
    void categoryWithItemsCannotBeDeletedButAnEmptyOneCan() {
        assertThatThrownBy(() -> service.deleteCategory(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Move or delete its items first");

        Category empty = service.createCategory(category("Specials", 6));
        service.deleteCategory(empty.getId());
        assertThat(service.listCategories()).hasSize(4);
    }
}
