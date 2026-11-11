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

class CreateFoundReportRequestTest {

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

    private CreateFoundReportRequest contact(String pickupInstructions, Boolean shareEmail) {
        return new CreateFoundReportRequest("Black wallet", "Wallet", "Black", "Leather wallet",
                LocalDate.now().minusDays(1), "Pleasantville", "Library", pickupInstructions, shareEmail);
    }

    private Set<String> invalidFields(CreateFoundReportRequest request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    @Test
    void pickupInstructionsAloneAreAccepted() {
        assertThat(validator.validate(contact("Front desk, ask for Sam", null))).isEmpty();
    }

    @Test
    void emailConsentAloneIsAccepted() {
        assertThat(validator.validate(contact(null, true))).isEmpty();
    }

    @Test
    void pickupInstructionsAndEmailConsentTogetherAreAccepted() {
        assertThat(validator.validate(contact("Front desk", true))).isEmpty();
    }

    @Test
    void neitherPickupInstructionsNorConsentIsRejected() {
        assertThat(invalidFields(contact(null, null))).containsExactly("contactMethodProvided");
        assertThat(invalidFields(contact(null, false))).containsExactly("contactMethodProvided");
    }

    @Test
    void blankPickupInstructionsWithoutConsentIsRejected() {
        assertThat(invalidFields(contact("   ", false))).containsExactly("contactMethodProvided");
    }

    @Test
    void overlongPickupInstructionsAreRejected() {
        assertThat(invalidFields(contact("x".repeat(501), true))).containsExactly("pickupInstructions");
    }

    @Test
    void sharedItemFieldRulesStillApply() {
        CreateFoundReportRequest request = new CreateFoundReportRequest("", "Wallet", "Black", "Leather wallet",
                LocalDate.now().plusDays(1), "Pleasantville", "Library", "Front desk", null);

        assertThat(invalidFields(request)).containsExactlyInAnyOrder("itemName", "date");
    }
}
