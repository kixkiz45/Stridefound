package edu.pace.laf.browse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.entities.User;
import edu.pace.laf.entities.UserType;
import edu.pace.laf.exceptions.UserNotFoundException;
import edu.pace.laf.matching.ReportSide;
import edu.pace.laf.repositories.ReportRepository;
import edu.pace.laf.repositories.UserRepository;

@DataJpaTest
@Import(BrowseService.class)
class BrowseDatabaseTest {
    @Autowired private BrowseService browse;
    @Autowired private ReportRepository reports;
    @Autowired private UserRepository users;
    private User owner;
    private User other;
    private Report wallet;

    @BeforeEach void data() {
        owner = user("browse-db-owner@pace.edu");
        other = user("browse-db-other@pace.edu");
        wallet = report(owner, "Black wallet", "Wallet", "Black", "Leather wallet with a silver zip", "NYC", "Library", "2026-09-10", ReportSide.FOUND, ReportStatus.ACTIVE);
        report(other, "Brown wallet", "Wallet", "Brown", "Small folding wallet", "Westchester", "Library", "2026-09-09", ReportSide.LOST, ReportStatus.ACTIVE);
        report(owner, "Notebook", "Books", "Blue", "Says 100%_study on the cover", "NYC", "Cafeteria", "2026-09-08", ReportSide.LOST, ReportStatus.ACTIVE);
        report(other, "Keys", "Keys", "Gray", "Keyring marked A\\B", "Westchester", "Gym", "2026-09-07", ReportSide.FOUND, ReportStatus.ACTIVE);
        for (ReportStatus status : new ReportStatus[]{ReportStatus.RESOLVED, ReportStatus.WITHDRAWN, ReportStatus.REMOVED}) {
            report(other, "Hidden wallet", "Wallet", "Black", "Not active", "NYC", "Library", "2026-09-10", ReportSide.FOUND, status);
        }
        reports.flush();
    }

    @Test void returnsOnlyActiveReportsAcrossOwners() {
        var result = search(Map.of());
        assertThat(result.totalItems()).isEqualTo(4);
        assertThat(result.items()).allMatch(item -> item.status() == ReportStatus.ACTIVE);
        assertThat(result.items()).extracting(BrowseReport::itemName).containsExactly("Black wallet", "Brown wallet", "Notebook", "Keys");
    }

    @Test void caseInsensitiveKeywordMatchesNameOrDescription() {
        assertThat(search(Map.of("q", " WALLET ")).totalItems()).isEqualTo(2);
        assertThat(search(Map.of("q", "SILVER ZIP")).items()).extracting(BrowseReport::id).containsExactly(wallet.getId());
    }

    @Test void allFiltersApplyTogether() {
        var result = search(Map.of("q", "wallet", "side", "found", "category", "wallet", "color", "black",
                "campus", "nyc", "place", "library", "dateFrom", "2026-09-10", "dateTo", "2026-09-10"));
        assertThat(result.items()).extracting(BrowseReport::id).containsExactly(wallet.getId());
    }

    @Test void mismatchedCampusExcludesAnOtherwiseMatchingItem() {
        assertThat(search(Map.of("side", "FOUND", "category", "Wallet", "campus", "Westchester")).items()).isEmpty();
    }

    @Test void datesAreInclusiveAndSupportOneBound() {
        assertThat(search(Map.of("dateFrom", "2026-09-09", "dateTo", "2026-09-10")).totalItems()).isEqualTo(2);
        assertThat(search(Map.of("dateFrom", "2026-09-10")).totalItems()).isEqualTo(1);
        assertThat(search(Map.of("dateTo", "2026-09-08")).totalItems()).isEqualTo(2);
    }

    @Test void symbolsAreNotSqlWildcards() {
        assertThat(search(Map.of("q", "%")).items()).extracting(BrowseReport::itemName).containsExactly("Notebook");
        assertThat(search(Map.of("q", "_")).items()).extracting(BrowseReport::itemName).containsExactly("Notebook");
        assertThat(search(Map.of("q", "\\")).items()).extracting(BrowseReport::itemName).containsExactly("Keys");
        assertThat(search(Map.of("q", "' OR 1=1 --")).items()).isEmpty();
    }

    @Test void pagingIsStableAndCountsAllMatchingRows() {
        var first = search(Map.of("size", "2"));
        var second = search(Map.of("size", "2", "page", "1"));
        assertThat(first.totalItems()).isEqualTo(4);
        assertThat(first.totalPages()).isEqualTo(2);
        assertThat(first.items()).extracting(BrowseReport::itemName).containsExactly("Black wallet", "Brown wallet");
        assertThat(second.items()).extracting(BrowseReport::itemName).containsExactly("Notebook", "Keys");
    }

    @Test void outOfRangePageIsEmptyWithoutLosingTheTotal() {
        var result = search(Map.of("page", "100"));
        assertThat(result.items()).isEmpty();
        assertThat(result.totalItems()).isEqualTo(4);
        assertThat(result.page()).isEqualTo(100);
    }

    @Test void emptyResultHasZeroTotalPages() {
        var result = search(Map.of("q", "telescope"));
        assertThat(result.totalItems()).isZero();
        assertThat(result.totalPages()).isZero();
    }

    @Test void closedReportIsNotAvailableById() {
        wallet.setStatus(ReportStatus.RESOLVED); reports.saveAndFlush(wallet);
        assertThatThrownBy(() -> browse.findActive(other.getEmail(), wallet.getId())).isInstanceOf(ActiveReportNotFoundException.class);
        assertThat(search(Map.of("q", "Black wallet")).items()).isEmpty();
    }

    @Test void otherUsersMayReadActiveItemFields() {
        assertThat(browse.findActive(other.getEmail(), wallet.getId()).itemName()).isEqualTo("Black wallet");
    }

    @Test void missingIdHasTheSameUnavailableResponse() {
        assertThatThrownBy(() -> browse.findActive(other.getEmail(), Long.MAX_VALUE)).isInstanceOf(ActiveReportNotFoundException.class);
    }

    @Test void deletedSessionAccountIsRejected() {
        assertThatThrownBy(() -> browse.search("missing@pace.edu", ReportSearchQuery.from(Map.of()))).isInstanceOf(UserNotFoundException.class);
    }

    @Test void newReportsAndEditsAreVisibleOnNextRequest() {
        report(owner, "Red wallet", "Wallet", "Red", "New post", "NYC", "Library", "2026-09-11", ReportSide.LOST, ReportStatus.ACTIVE);
        reports.flush();
        assertThat(search(Map.of("q", "wallet")).totalItems()).isEqualTo(3);
        wallet.setColor("Blue"); reports.saveAndFlush(wallet);
        assertThat(search(Map.of("color", "Black")).items()).isEmpty();
        assertThat(search(Map.of("color", "Blue", "category", "Wallet")).totalItems()).isEqualTo(1);
    }

    @Test void statusParameterCannotRevealClosedReports() {
        assertThat(search(Map.of("status", "REMOVED")).totalItems()).isEqualTo(4);
    }

    private BrowseResults search(Map<String, String> filters) { return browse.search(owner.getEmail(), ReportSearchQuery.from(filters)); }
    private User user(String email) { return users.saveAndFlush(User.builder().name("Test user").email(email).passwordHash("test-only").userType(UserType.STUDENT).build()); }
    private Report report(User who, String name, String category, String color, String desc, String campus, String place,
            String date, ReportSide side, ReportStatus status) {
        return reports.save(Report.builder().owner(who).itemName(name).category(category).color(color).description(desc)
                .campus(campus).place(place).eventDate(LocalDate.parse(date)).side(side).status(status).build());
    }
}
