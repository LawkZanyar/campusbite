package com.campusbite.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;

import javax.validation.ConstraintViolation;
import javax.validation.Validation;
import javax.validation.Validator;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * M1 Authentication & Accounts (owner: Lawk).
 * Checks the validation annotations of RegisterForm with a Bean Validation Validator -
 * the same thing Spring runs when a controller parameter is marked @Valid.
 */
class RegisterFormValidationTest {

    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private RegisterForm validForm() {
        RegisterForm form = new RegisterForm();
        form.setFullName("Sara Ali");
        form.setEmail("sara@uni.edu");
        form.setPassword("secret123");
        form.setConfirmPassword("secret123");
        return form;
    }

    /** The names of the fields that have an error. */
    private Set<String> fieldsWithErrors(RegisterForm form) {
        Set<String> fields = new HashSet<>();
        for (ConstraintViolation<RegisterForm> violation : validator.validate(form)) {
            fields.add(violation.getPropertyPath().toString());
        }
        return fields;
    }

    @Test
    void aCorrectFormHasNoErrors() {
        assertThat(fieldsWithErrors(validForm())).isEmpty();
    }

    @Test
    void emptyNameIsAnError() {
        RegisterForm form = validForm();
        form.setFullName("   ");
        assertThat(fieldsWithErrors(form)).containsExactly("fullName");
    }

    @Test
    void badEmailIsAnError() {
        RegisterForm form = validForm();
        form.setEmail("not-an-email");
        assertThat(fieldsWithErrors(form)).containsExactly("email");
    }

    @Test
    void sevenCharacterPasswordIsTooShort() {
        RegisterForm form = validForm();
        form.setPassword("abc1234");
        assertThat(fieldsWithErrors(form)).containsExactly("password");
    }

    @Test
    void passwordWithoutDigitIsAnError() {
        RegisterForm form = validForm();
        form.setPassword("abcdefgh");
        assertThat(fieldsWithErrors(form)).containsExactly("password");
    }
}
