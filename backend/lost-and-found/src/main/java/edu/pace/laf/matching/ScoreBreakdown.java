package edu.pace.laf.matching;

/**
 * Points earned on each of the five matching factors, plus the total out of 100.
 * {@code dayGap} is the found date minus the lost date in days (null if a date is missing).
 */
public record ScoreBreakdown(
        int category,
        int description,
        int color,
        int date,
        int location,
        Integer dayGap) {

    public int total() {
        return category + description + color + date + location;
    }
}
