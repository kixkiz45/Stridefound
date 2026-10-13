package edu.pace.laf.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

public record CreateLostReportRequest(
        @NotBlank @Size(max = 255) String itemName,
        @NotBlank @Size(max = 255) String category,
        @NotBlank @Size(max = 255) String color,
        @NotBlank @Size(max = 1000) String description,
        @NotNull @PastOrPresent(message = "must not be in the future") LocalDate date,
        @NotBlank @Size(max = 255) String campus,
        @NotBlank @Size(max = 255) String place) {
}
