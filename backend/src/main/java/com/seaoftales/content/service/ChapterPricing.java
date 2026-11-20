package com.seaoftales.content.service;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Counts visible edition text (HTML entities are decoded by the HTML parser) and prices it in whole credits. */
public final class ChapterPricing {
    private ChapterPricing() { }

    public static long characterCount(String html) {
        if (html == null) throw new IllegalArgumentException("Finalized chapter content is required.");
        StringBuilder visible = new StringBuilder();
        appendVisible(Jsoup.parseBodyFragment(html).body(), visible);
        String text = visible.toString();
        if (isWhitespaceOnly(text))
            throw new IllegalArgumentException("Empty finalized chapter content cannot be priced.");
        return text.codePointCount(0, text.length());
    }

    public static boolean isWhitespaceOnly(String text) {
        return text == null || text.isEmpty()
                || text.codePoints().allMatch(point -> Character.isWhitespace(point) || Character.isSpaceChar(point));
    }

    public static long price(String html) {
        return priceFromCharacterCount(characterCount(html));
    }

    public static long priceFromCharacterCount(long count) {
        if (count <= 0) throw new IllegalArgumentException("Nonempty finalized content is required.");
        // ceil(count * 12 / 10000), with exact arithmetic to reject overflow rather than undercharge.
        long numerator = Math.multiplyExact(count, 12L);
        return Math.max(1L, Math.addExact(numerator, 9_999L) / 10_000L);
    }

    public static String contentHash(String html) {
        try { return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(html.getBytes(StandardCharsets.UTF_8))); }
        catch (java.security.NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
    }

    private static void appendVisible(Node node, StringBuilder output) {
        if (node instanceof TextNode text) { output.append(text.getWholeText()); return; }
        if (!(node instanceof Element element)) return;
        String tag = element.normalName();
        // These elements do not contribute rendered chapter text.
        if (isNonVisible(element)) return;
        if ("br".equals(tag)) { output.append('\n'); return; }
        boolean firstChild = true;
        for (Node child : element.childNodes()) {
            if (child instanceof Element childElement && isNonVisible(childElement)) continue;
            if (child instanceof Element childElement && childElement.isBlock() && !firstChild
                    && output.length() > 0 && output.charAt(output.length()-1) != '\n') output.append('\n');
            appendVisible(child, output);
            firstChild = false;
        }
    }

    private static boolean isNonVisible(Element element) {
        String tag = element.normalName();
        return "script".equals(tag) || "style".equals(tag) || "template".equals(tag) || "noscript".equals(tag)
                || element.hasAttr("hidden") || "true".equalsIgnoreCase(element.attr("aria-hidden"));
    }
}
