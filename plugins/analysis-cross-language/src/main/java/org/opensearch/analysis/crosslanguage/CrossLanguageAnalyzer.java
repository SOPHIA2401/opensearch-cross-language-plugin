package org.opensearch.analysis.crosslanguage;

import org.opensearch.analysis.crosslanguage.GermanToEnglishTokenFilter;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.LowerCaseFilter;
import org.apache.lucene.analysis.StopFilter;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.de.GermanNormalizationFilter;
import org.apache.lucene.analysis.en.EnglishAnalyzer;
import org.apache.lucene.analysis.standard.StandardTokenizer;

import java.util.List;
import java.util.Map;

/**
 * Analyzer that processes German and English text for cross-language search.
 * Pipeline: StandardTokenizer → LowerCase → GermanNormalization → DE/EN Bridge → StopWords.
 */
public class CrossLanguageAnalyzer extends Analyzer {

    private final Map<String, List<String>> dictionary;

    /**
     * Creates a new CrossLanguageAnalyzer using the provided bilingual dictionary.
     *
     * @param dictionary map of German tokens to their English translations
     */
    public CrossLanguageAnalyzer(Map<String, List<String>> dictionary) {
        this.dictionary = dictionary;
    }

    @Override
    protected TokenStreamComponents createComponents(String fieldName) {
        StandardTokenizer tokenizer = new StandardTokenizer();

        TokenStream stream = tokenizer;
        stream = new LowerCaseFilter(stream);
        // GermanNormalizationFilter:  ü→u, ö→o, ä→a, ß→ss
        // Ensures "Hütte" and "hutte" both match dictionary key "hutte"
        stream = new GermanNormalizationFilter(stream);
        // Core: expand German tokens to English synonyms at same position
        stream = new GermanToEnglishTokenFilter(stream, dictionary);
        // Remove English stopwords (the, a, is, ...) after expansion
        stream = new StopFilter(stream, EnglishAnalyzer.ENGLISH_STOP_WORDS_SET);

        return new TokenStreamComponents(tokenizer, stream);
    }

    @Override
    protected TokenStream normalize(String fieldName, TokenStream in) {
        // Used for keyword normalization (exact match fields)
        TokenStream stream = new LowerCaseFilter(in);
        stream = new GermanNormalizationFilter(stream);
        return stream;
    }
}