package edu.pace.laf.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

/**
 * Full-replacement edit of an existing report's details. Side and status are not editable here;
 * side never changes, and status changes only through withdraw. Whether pickup instructions or
 * email-sharing consent is required depends on the target report's side, which this DTO does not
 * know, so that check is enforced in {@code ReportService} once the existing report is loaded.
 */
public record UpdateReportRequest(
        @NotBlank @Size(max = 255) String itemName,
        @NotBlank @Size(max = 255) String category,
        @NotBlank @Size(max = 255) String color,
        @Size(max = 1000) String description,
        @NotNull @PastOrPresent(message = "must not be in the future") LocalDate date,
        @NotBlank @Size(max = 255) String campus,
        @NotBlank @Size(max = 255) String place,
        @Size(max = 500) String pickupInstructions,
        Boolean shareEmail) {
}
