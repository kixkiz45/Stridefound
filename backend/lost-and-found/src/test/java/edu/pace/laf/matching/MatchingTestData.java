package edu.pace.laf.matching;

import java.time.LocalDate;
import java.util.List;

/**
 * Fictional reports for matching tests, built around the Project Plan wallet story:
 * a student loses a black wallet in the NYC library and a faculty member finds a similar
 * wallet there. All people and details are made up.
 */
final class MatchingTestData {

    static final long STUDENT = 101L;   // posts the lost wallet
    static final long FACULTY = 202L;   // posts the found wallet
    static final long OTHER = 303L;     // another finder
    static final long ANOTHER = 404L;   // posts unrelated reports

    static final LocalDate SEP_10 = LocalDate.of(2026, 9, 10);

    static final long LOST_WALLET = 1L;
    static final long FOUND_WALLET_LIBRARY = 2L;
    static final long FOUND_WALLET_STUDENT_CENTER = 3L;
    static final long FOUND_WATER_BOTTLE = 4L;
    static final long FOUND_WALLET_RESOLVED = 5L;
    static final long FOUND_WALLET_BY_STUDENT = 6L;
    static final long FOUND_KEYS_WESTCHESTER = 7L;
    static final long LOST_KEYS = 8L;

    private MatchingTestData() {
    }

    static MatchableReport lostWallet() {
        return new MatchableReport(LOST_WALLET, STUDENT, ReportSide.LOST, true,
                "Black wallet", "Wallet", "Black", "Small black leather wallet with a zip pocket.",
                SEP_10, "NYC", "Library");
    }

    static MatchableReport foundWalletLibrary() {
        return new MatchableReport(FOUND_WALLET_LIBRARY, FACULTY, ReportSide.FOUND, true,
                "Black wallet", "Wallet", "Black", "Black leather wallet found on a library table.",
                SEP_10.plusDays(1), "NYC", "Library");
    }

    static MatchableReport foundWalletStudentCenter() {
        return new MatchableReport(FOUND_WALLET_STUDENT_CENTER, OTHER, ReportSide.FOUND, true,
                "Wallet", "Wallet", "Black", "Wallet with a few receipts inside.",
                SEP_10.plusDays(2), "NYC", "Student Center");
    }

    static MatchableReport foundWaterBottle() {
        return new MatchableReport(FOUND_WATER_BOTTLE, ANOTHER, ReportSide.FOUND, true,
                "Water bottle", "Bottle", "Blue", "Metal water bottle with stickers.",
                SEP_10, "NYC", "Library");
    }

    static MatchableReport foundWalletResolved() {
        return new MatchableReport(FOUND_WALLET_RESOLVED, OTHER, ReportSide.FOUND, false,
                "Black wallet", "Wallet", "Black", "Small black leather wallet.",
                SEP_10, "NYC", "Library");
    }

    /** Same owner as the lost wallet - must never be suggested to them. */
    static MatchableReport foundWalletByStudent() {
        return new MatchableReport(FOUND_WALLET_BY_STUDENT, STUDENT, ReportSide.FOUND, true,
                "Black wallet", "Wallet", "Black", "Small black leather wallet.",
                SEP_10, "NYC", "Library");
    }

    static MatchableReport foundKeysWestchester() {
        return new MatchableReport(FOUND_KEYS_WESTCHESTER, ANOTHER, ReportSide.FOUND, true,
                "Car keys", "Keys", "Silver", "Two keys on a red lanyard.",
                SEP_10.plusDays(20), "Westchester", "Library");
    }

    static MatchableReport lostKeys() {
        return new MatchableReport(LOST_KEYS, OTHER, ReportSide.LOST, true,
                "Keys", "Keys", "Silver", "Keys on a red lanyard.",
                SEP_10.plusDays(18), "Westchester", "Library");
    }

    static List<MatchableReport> walletStory() {
        return List.of(lostWallet(), foundWalletLibrary(), foundWalletStudentCenter(), foundWaterBottle(),
                foundWalletResolved(), foundWalletByStudent(), foundKeysWestchester(), lostKeys());
    }
}
