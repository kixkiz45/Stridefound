package edu.pace.laf.browse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import edu.pace.laf.matching.ReportSide;

class ReportSearchQueryTest {
    @Test void emptySearchHasSafeDefaults() {
        var query = ReportSearchQuery.from(Map.of());
        assertThat(query.q()).isEmpty();
        assertThat(query.side()).isNull();
        assertThat(query.page()).isZero();
        assertThat(query.size()).isEqualTo(6);
        assertThat(query.dateFrom()).isNull();
    }

    @Test void trimsFieldsAndAcceptsEitherSideCase() {
        var query = ReportSearchQuery.from(Map.of("q", " WALLET ", "side", " found ", "category", " Wallet ",
                "color", " Black ", "campus", " NYC ", "place", " Library "));
        assertThat(query.q()).isEqualTo("WALLET");
        assertThat(query.side()).isEqualTo(ReportSide.FOUND);
        assertThat(query.category()).isEqualTo("Wallet");
        assertThat(query.color()).isEqualTo("Black");
        assertThat(query.campus()).isEqualTo("NYC");
        assertThat(query.place()).isEqualTo("Library");
    }

    @Test void acceptsSameDayRange() {
        var query = ReportSearchQuery.from(Map.of("dateFrom", "2026-09-10", "dateTo", "2026-09-10"));
        assertThat(query.dateFrom()).isEqualTo(LocalDate.of(2026, 9, 10));
        assertThat(query.dateTo()).isEqualTo(query.dateFrom());
    }

    @Test void acceptsOneDateBound() {
        assertThat(ReportSearchQuery.from(Map.of("dateTo", "2026-09-10")).dateFrom()).isNull();
        assertThat(ReportSearchQuery.from(Map.of("dateFrom", "2026-09-10")).dateTo()).isNull();
    }

    @Test void rejectsReversedDates() { rejects(Map.of("dateFrom", "2026-10-01", "dateTo", "2026-09-01"), "dateTo"); }

    @ParameterizedTest @ValueSource(strings = {"2026-02-30", "2026-02-29", "not-a-date", "2026-9-1", "0000-01-01", "2026-13-01"})
    void rejectsInvalidDates(String date) { rejects(Map.of("dateFrom", date), "dateFrom"); }

    @Test void acceptsLeapDay() { assertThat(ReportSearchQuery.from(Map.of("dateFrom", "2024-02-29")).dateFrom()).isNotNull(); }

    @ParameterizedTest @ValueSource(strings = {"ALL", "BOTH", "RESOLVED", "DELETE"})
    void rejectsUnknownSide(String side) { rejects(Map.of("side", side), "side"); }

    @ParameterizedTest @CsvSource({"page,-1", "page,1.5", "page,+1", "page,100001", "page,99999999999999999", "size,0", "size,61", "size,abc", "size,-5"})
    void rejectsInvalidPaging(String key, String value) { rejects(Map.of(key, value), key); }

    @Test void acceptsPagingBoundaries() {
        var query = ReportSearchQuery.from(Map.of("page", "100000", "size", "60"));
        assertThat(query.page()).isEqualTo(100000);
        assertThat(query.size()).isEqualTo(60);
    }

    @Test void rejectsLongSearchAndFilters() {
        rejects(Map.of("q", "x".repeat(1001)), "q");
        for (String key : new String[]{"category", "color", "campus", "place"}) rejects(Map.of(key, "x".repeat(256)), key);
    }

    @Test void acceptsLengthBoundaries() {
        assertThat(ReportSearchQuery.from(Map.of("q", "x".repeat(1000), "place", "x".repeat(255))).q()).hasSize(1000);
    }

    @Test void whitespaceIsNoFilter() {
        assertThat(ReportSearchQuery.from(Map.of("q", "  ", "side", " ", "dateFrom", " ", "page", " ")).side()).isNull();
    }

    @Test void percentUnderscoreAndBackslashAreLiteral() {
        assertThat(ReportSearchQuery.literalContainsPattern("100%_\\Black")).isEqualTo("%100\\%\\_\\\\black%");
    }

    @Test void unknownStatusCannotChangeSearchStatus() {
        assertThat(ReportSearchQuery.from(Map.of("status", "REMOVED")).q()).isEmpty();
    }

    @Test void collectsSeveralFieldErrors() {
        Map<String, String> values = new HashMap<>();
        values.put("side", "bad"); values.put("size", "0"); values.put("dateTo", "bad");
        try { ReportSearchQuery.from(values); throw new AssertionError("Should reject"); }
        catch (SearchValidationException error) { assertThat(error.getFieldErrors()).containsKeys("side", "size", "dateTo"); }
    }

    private void rejects(Map<String, String> input, String key) {
        assertThatThrownBy(() -> ReportSearchQuery.from(input)).isInstanceOfSatisfying(SearchValidationException.class,
                error -> assertThat(error.getFieldErrors()).containsKey(key));
    }
}
