package edu.pace.laf.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The reason an admin gives for removing a report; the author will see it. */
public record RemoveReportRequest(
        @NotBlank(message = "A removal reason is required") @Size(max = 500, message = "Reason must be 500 characters or fewer") String reason) {
}
