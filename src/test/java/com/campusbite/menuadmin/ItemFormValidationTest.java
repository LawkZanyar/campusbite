package com.campusbite.menuadmin;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;

import javax.validation.ConstraintViolation;
import javax.validation.Validation;
import javax.validation.Validator;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * M4 Menu & Stock Management (owner: Pasha).
 * Checks the validation annotations of ItemForm and CategoryForm, the same checks
 * Spring runs for @Valid in the controller.
 */
class ItemFormValidationTest {

    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private ItemForm validItem() {
        ItemForm form = new ItemForm();
        form.setName("Tea with milk");
        form.setPriceIqd(750);
        form.setCategoryId(3L);
        return form;
    }

    private <T> Set<String> errors(T form) {
        Set<String> fields = new HashSet<>();
        for (ConstraintViolation<T> violation : validator.validate(form)) {
            fields.add(violation.getPropertyPath().toString());
        }
        return fields;
    }

    @Test
    void validItemHasNoErrors() {
        assertThat(errors(validItem())).isEmpty();
    }

    @Test
    void blankNameAndMissingCategory() {
        ItemForm form = validItem();
        form.setName(" ");
        form.setCategoryId(null);
        assertThat(errors(form)).containsExactlyInAnyOrder("name", "categoryId");
    }

    @Test
    void priceTooLowOrTooHigh() {
        ItemForm form = validItem();
        form.setPriceIqd(0);
        assertThat(errors(form)).containsExactly("priceIqd");
        form.setPriceIqd(200000);
        assertThat(errors(form)).containsExactly("priceIqd");
    }

    @Test
    void negativeDailyStock() {
        ItemForm form = validItem();
        form.setDailyStock(-1);
        assertThat(errors(form)).containsExactly("dailyStock");
    }

    @Test
    void categoryNameRequired() {
        CategoryForm form = new CategoryForm();
        form.setName("");
        assertThat(errors(form)).containsExactly("name");
    }
}
