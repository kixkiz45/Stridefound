package edu.pace.laf.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class CreateLostReportRequestTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeFactory() {
        factory.close();
    }

    private CreateLostReportRequest withDate(LocalDate date) {
        return new CreateLostReportRequest("Black wallet", "Wallet", "Black", "Leather wallet", date,
                "Pleasantville", "Library");
    }

    private Set<String> invalidFields(CreateLostReportRequest request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(java.util.stream.Collectors.toSet());
    }

    @Test
    void validRequestHasNoViolations() {
        assertThat(validator.validate(withDate(LocalDate.now().minusDays(1)))).isEmpty();
    }

    @Test
    void todayIsAccepted() {
        assertThat(validator.validate(withDate(LocalDate.now()))).isEmpty();
    }

    @Test
    void futureDateIsRejected() {
        assertThat(invalidFields(withDate(LocalDate.now().plusDays(1)))).containsExactly("date");
    }

    @Test
    void missingDateIsRejected() {
        assertThat(invalidFields(withDate(null))).containsExactly("date");
    }

    @Test
    void blankAndNullTextFieldsAreRejected() {
        CreateLostReportRequest request = new CreateLostReportRequest("", " ", null, "", LocalDate.now(),
                " ", null);

        assertThat(invalidFields(request))
                .containsExactlyInAnyOrder("itemName", "category", "color", "campus", "place");
    }

    @Test
    void blankOrNullDescriptionIsAccepted() {
        assertThat(invalidFields(new CreateLostReportRequest("Black wallet", "Wallet", "Black", null,
                LocalDate.now(), "Pleasantville", "Library"))).isEmpty();
        assertThat(invalidFields(new CreateLostReportRequest("Black wallet", "Wallet", "Black", "  ",
                LocalDate.now(), "Pleasantville", "Library"))).isEmpty();
    }

    @Test
    void overlongDescriptionIsRejected() {
        CreateLostReportRequest request = new CreateLostReportRequest("Black wallet", "Wallet", "Black",
                "x".repeat(1001), LocalDate.now(), "Pleasantville", "Library");

        assertThat(invalidFields(request)).containsExactly("description");
    }
}
