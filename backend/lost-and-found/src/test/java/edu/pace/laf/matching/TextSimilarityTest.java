package edu.pace.laf.matching;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

class TextSimilarityTest {

    @Test
    void ignoresCapitalizationAndPunctuation() {
        assertEquals(1.0, TextSimilarity.similarity("BLACK wallet!", "black, Wallet"), 1e-9);
    }

    @Test
    void dropsFillerWordsAndFoldsPlurals() {
        assertEquals(Set.of("key", "red", "lanyard"), TextSimilarity.words("The keys on a red lanyard"));
    }

    @Test
    void identicalTextIsFullySimilar() {
        assertEquals(1.0, TextSimilarity.similarity("small leather wallet", "small leather wallet"), 1e-9);
    }

    @Test
    void unrelatedTextHasNoSimilarity() {
        assertEquals(0.0, TextSimilarity.similarity("black wallet", "blue umbrella"), 1e-9);
    }

    @Test
    void partialOverlapUsesDiceCoefficient() {
        // {black, leather, wallet} vs {black, wallet, receipt}: 2 shared -> 2*2/(3+3)
        assertEquals(4.0 / 6.0, TextSimilarity.similarity("black leather wallet", "black wallet receipts"), 1e-9);
    }

    @Test
    void blankOrMissingTextIsZero() {
        assertEquals(0.0, TextSimilarity.similarity(null, "wallet"), 1e-9);
        assertEquals(0.0, TextSimilarity.similarity("   ", "wallet"), 1e-9);
        assertTrue(TextSimilarity.words(null).isEmpty());
    }
}
