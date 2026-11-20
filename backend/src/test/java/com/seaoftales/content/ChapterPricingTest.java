package com.seaoftales.content;

import com.seaoftales.content.service.ChapterPricing;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChapterPricingTest {
    @Test void countsVisibleTextAndDecodesEntities() {
        assertEquals(5, ChapterPricing.characterCount("<p title='ignored'>A&amp; B!</p>"));
    }

    @Test void countsSupplementaryUnicodeAsOneCodePoint() {
        assertEquals(1, ChapterPricing.characterCount("😀"));
    }

    @Test void pricesUsingIntegerCeiling() {
        assertEquals(1, ChapterPricing.price("x"));
        assertEquals(1, ChapterPricing.price("x".repeat(833)));
        assertEquals(2, ChapterPricing.price("x".repeat(834)));
        assertEquals(13, ChapterPricing.price("x".repeat(10_001)));
    }

    @Test void rejectsMissingEmptyAndOverflowingContent() {
        assertThrows(IllegalArgumentException.class, () -> ChapterPricing.price(null));
        assertThrows(IllegalArgumentException.class, () -> ChapterPricing.price("<p> \n </p>"));
        assertThrows(IllegalArgumentException.class, () -> ChapterPricing.price("&nbsp;&#x2003;"));
        assertThrows(ArithmeticException.class, () -> ChapterPricing.priceFromCharacterCount(Long.MAX_VALUE));
        assertThrows(IllegalArgumentException.class, () -> ChapterPricing.price("<script>hidden()</script><style>.x{}</style><p><br></p>"));
        assertEquals(7, ChapterPricing.characterCount("<p>Visible<script>hidden()</script></p>"));
    }
}
