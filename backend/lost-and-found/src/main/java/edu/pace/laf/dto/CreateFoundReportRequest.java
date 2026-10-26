package edu.pace.laf.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

/**
 * Details of a found item. The reporter must give pickup instructions, agree to share their university
 * email, or both, so the owner has a way to get the item back.
 */
public record CreateFoundReportRequest(
        @NotBlank @Size(max = 255) String itemName,
        @NotBlank @Size(max = 255) String category,
        @NotBlank @Size(max = 255) String color,
        @NotBlank @Size(max = 1000) String description,
        @NotNull @PastOrPresent(message = "must not be in the future") LocalDate date,
        @NotBlank @Size(max = 255) String campus,
        @NotBlank @Size(max = 255) String place,
        @Size(max = 500) String pickupInstructions,
        Boolean shareEmail) {

    /** Reported to clients under the field name {@code contactMethodProvided}. */
    @AssertTrue(message = "Provide pickup instructions or agree to share your university email")
    public boolean isContactMethodProvided() {
        return hasPickupInstructions() || Boolean.TRUE.equals(shareEmail);
    }

    private boolean hasPickupInstructions() {
        return pickupInstructions != null && !pickupInstructions.isBlank();
    }
}
