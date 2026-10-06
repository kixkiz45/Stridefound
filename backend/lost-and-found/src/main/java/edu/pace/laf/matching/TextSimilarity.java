package edu.pace.laf.matching;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Word-overlap similarity for short item descriptions.
 *
 * <p>Text is lower-cased, punctuation is removed, common filler words are dropped and
 * simple plurals are folded ("keys" and "key" count as the same word). Similarity is the
 * Dice coefficient of the two word sets: 2 x shared words / (words in A + words in B),
 * which gives a value from 0.0 (nothing in common) to 1.0 (same words).</p>
 *
 * <p>Synonyms ("purse" vs "wallet") are a listed future improvement and are not handled.</p>
 */
public final class TextSimilarity {

    private static final Set<String> STOP_WORDS = Set.of(
            "a", "an", "the", "and", "or", "of", "in", "on", "at", "to", "for", "with",
            "is", "it", "its", "was", "has", "have", "my", "i", "this", "that", "near",
            "some", "very", "from", "by", "as", "be", "left", "lost", "found");

    private TextSimilarity() {
    }

    /** Normalized, de-duplicated words of the text. Null or blank text gives an empty set. */
    public static Set<String> words(String text) {
        Set<String> result = new HashSet<>();
        if (text == null || text.isBlank()) {
            return result;
        }
        String cleaned = text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ");
        for (String token : cleaned.trim().split("\\s+")) {
            if (token.length() < 2 || STOP_WORDS.contains(token)) {
                continue;
            }
            result.add(singular(token));
        }
        return result;
    }

    /** Dice similarity of the two texts, from 0.0 to 1.0. */
    public static double similarity(String first, String second) {
        Set<String> a = words(first);
        Set<String> b = words(second);
        if (a.isEmpty() || b.isEmpty()) {
            return 0.0;
        }
        Set<String> shared = new HashSet<>(a);
        shared.retainAll(b);
        return (2.0 * shared.size()) / (a.size() + b.size());
    }

    private static String singular(String word) {
        if (word.length() > 4 && word.endsWith("ies")) {
            return word.substring(0, word.length() - 3) + "y";
        }
        if (word.length() > 4 && (word.endsWith("sses") || word.endsWith("shes") || word.endsWith("ches")
                || word.endsWith("xes"))) {
            return word.substring(0, word.length() - 2);
        }
        if (word.length() > 3 && word.endsWith("s") && !word.endsWith("ss") && !word.endsWith("us")) {
            return word.substring(0, word.length() - 1);
        }
        return word;
    }
}
