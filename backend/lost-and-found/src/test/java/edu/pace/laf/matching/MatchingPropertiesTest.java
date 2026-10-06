package edu.pace.laf.matching;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class MatchingPropertiesTest {

    @Test
    void defaultsMatchTheProjectPlan() {
        MatchingProperties p = MatchingProperties.defaults();
        assertEquals(30, p.categoryWeight());
        assertEquals(25, p.descriptionWeight());
        assertEquals(15, p.colorWeight());
        assertEquals(15, p.dateWeight());
        assertEquals(15, p.locationWeight());
        assertEquals(30, p.minimumScore());
        assertEquals(5, p.maxResults());
    }

    @Test
    void weightsMustAddUpTo100() {
        assertThrows(IllegalArgumentException.class, () -> new MatchingProperties(30, 25, 15, 15, 20, 30, 5));
    }

    @Test
    void rejectsNegativeWeightsAndBadLimits() {
        assertThrows(IllegalArgumentException.class, () -> new MatchingProperties(-5, 60, 15, 15, 15, 30, 5));
        assertThrows(IllegalArgumentException.class, () -> new MatchingProperties(30, 25, 15, 15, 15, 101, 5));
        assertThrows(IllegalArgumentException.class, () -> new MatchingProperties(30, 25, 15, 15, 15, 30, 0));
    }
}
