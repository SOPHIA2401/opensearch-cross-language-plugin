package org.opensearch.analysis.crosslanguage;

import org.apache.lucene.analysis.TokenFilter;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.analysis.tokenattributes.PositionIncrementAttribute;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;

/**
 * Expands German tokens to include their English translations as synonyms.
 *
 * Example:  "hund"  →  emits  "hund" (posIncr=1)  then  "dog" (posIncr=0)
 *
 * posIncr=0 means Lucene treats them as occupying the same position,
 * so a query for "dog" will match a document indexed with "hund".
 */
public final class GermanToEnglishTokenFilter extends TokenFilter {

    private final CharTermAttribute          termAttr    = addAttribute(CharTermAttribute.class);
    private final PositionIncrementAttribute posIncrAttr = addAttribute(PositionIncrementAttribute.class);

    private final Map<String, List<String>> dictionary;

    // Pending English translations to emit after the current German token
    private final Deque<String> pendingTranslations = new ArrayDeque<>();

    /**
     * Creates a new filter wrapping the given token stream.
     *
     * @param input      the upstream token stream
     * @param dictionary map of German tokens to English translations
     */
    public GermanToEnglishTokenFilter(TokenStream input, Map<String, List<String>> dictionary) {
        super(input);
        this.dictionary = dictionary;
    }

    @Override
    public boolean incrementToken() throws IOException {
        // Drain any queued English synonyms first
        if (!pendingTranslations.isEmpty()) {
            String translation = pendingTranslations.poll();
            // Reuse current attribute state, just overwrite term + position
            termAttr.setEmpty().append(translation);
            posIncrAttr.setPositionIncrement(0);  // ← same position as German token
            return true;
        }

        // Pull next token from upstream (StandardTokenizer → LowerCase → GermanNormalization)
        if (!input.incrementToken()) {
            return false;   // end of stream
        }

        // Look up the token in the dictionary
        String term = termAttr.toString();  // already lowercased upstream
        List<String> translations = dictionary.get(term);

        if (translations != null && !translations.isEmpty()) {
            pendingTranslations.addAll(translations);
        }

        // Always emit the original token (German or English) first with its natural posIncr
        return true;
    }

    @Override
    public void reset() throws IOException {
        super.reset();
        pendingTranslations.clear();
    }
}