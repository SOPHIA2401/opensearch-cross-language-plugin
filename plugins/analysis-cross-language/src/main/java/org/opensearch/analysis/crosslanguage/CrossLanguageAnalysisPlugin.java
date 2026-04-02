package org.opensearch.analysis.crosslanguage;

import org.apache.lucene.analysis.Analyzer;
import org.opensearch.index.analysis.AnalyzerProvider;
import org.opensearch.index.analysis.TokenFilterFactory;
import org.opensearch.indices.analysis.AnalysisModule.AnalysisProvider;
import org.opensearch.plugins.AnalysisPlugin;
import org.opensearch.plugins.Plugin;

import org.opensearch.analysis.crosslanguage.CrossLanguageAnalyzerProvider;
import org.opensearch.analysis.crosslanguage.GermanToEnglishTokenFilterFactory;

import java.util.Map;

/**
 * OpenSearch plugin that registers the cross-language token filter and analyzer.
 * Allows German documents to be found by English queries using synonym expansion.
 */
public class CrossLanguageAnalysisPlugin extends Plugin implements AnalysisPlugin {

    /**
     * Creates a new instance of the CrossLanguageAnalysisPlugin.
     */
    public CrossLanguageAnalysisPlugin() {
        super();
    }

    /**
     * Registers "de_en_bridge" as a named token filter.
     * Use it in custom analyzers via index settings.
     */
    @Override
    public Map<String, AnalysisProvider<TokenFilterFactory>> getTokenFilters() {
        return Map.of(
            "de_en_bridge", GermanToEnglishTokenFilterFactory::new
        );
    }

    /**
     * Registers "cross_language" as a ready-made analyzer.
     * Combines standard tokenization + German normalization + DE→EN expansion.
     */
    @Override
    public Map<String, AnalysisProvider<AnalyzerProvider<? extends Analyzer>>> getAnalyzers() {
        return Map.of(
            "cross_language", CrossLanguageAnalyzerProvider::new
        );
    }
}