package edu.pace.laf.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class UpdateReportRequestTest {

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

    private UpdateReportRequest withDate(LocalDate date) {
        return new UpdateReportRequest("Black wallet", "Wallet", "Black", "Leather wallet", date,
                "Pleasantville", "Library", null, null);
    }

    private Set<String> invalidFields(UpdateReportRequest request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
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
        UpdateReportRequest request = new UpdateReportRequest("", " ", null, "", LocalDate.now(),
                " ", null, null, null);

        assertThat(invalidFields(request))
                .containsExactlyInAnyOrder("itemName", "category", "color", "campus", "place");
    }

    @Test
    void blankOrNullDescriptionIsAccepted() {
        assertThat(invalidFields(new UpdateReportRequest("Black wallet", "Wallet", "Black", null,
                LocalDate.now(), "Pleasantville", "Library", null, null))).isEmpty();
        assertThat(invalidFields(new UpdateReportRequest("Black wallet", "Wallet", "Black", "  ",
                LocalDate.now(), "Pleasantville", "Library", null, null))).isEmpty();
    }

    @Test
    void overlongDescriptionIsRejected() {
        UpdateReportRequest request = new UpdateReportRequest("Black wallet", "Wallet", "Black",
                "x".repeat(1001), LocalDate.now(), "Pleasantville", "Library", null, null);

        assertThat(invalidFields(request)).containsExactly("description");
    }

    @Test
    void overlongPickupInstructionsAreRejected() {
        UpdateReportRequest request = new UpdateReportRequest("Black wallet", "Wallet", "Black",
                "Leather wallet", LocalDate.now(), "Pleasantville", "Library", "x".repeat(501), null);

        assertThat(invalidFields(request)).containsExactly("pickupInstructions");
    }

    @Test
    void missingPickupInstructionsAndShareEmailHasNoViolations() {
        // Whether a contact method is required depends on the target report's side, which this DTO
        // doesn't know — that rule is enforced in ReportService, not here.
        UpdateReportRequest request = new UpdateReportRequest("Black wallet", "Wallet", "Black",
                "Leather wallet", LocalDate.now(), "Pleasantville", "Library", null, null);

        assertThat(validator.validate(request)).isEmpty();
    }
}
