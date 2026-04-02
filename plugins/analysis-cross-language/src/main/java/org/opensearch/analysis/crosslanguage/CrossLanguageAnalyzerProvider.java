package org.opensearch.analysis.crosslanguage;

// Explicit imports — required when compiler can't resolve same-package classes
import org.opensearch.analysis.crosslanguage.BillingualDictionary;
import org.opensearch.analysis.crosslanguage.CrossLanguageAnalyzer;

import org.opensearch.common.settings.Settings;
import org.opensearch.env.Environment;
import org.opensearch.index.IndexSettings;
import org.opensearch.index.analysis.AbstractIndexAnalyzerProvider;

/**
 * Provider that supplies {@link CrossLanguageAnalyzer} instances to OpenSearch's analysis registry.
 */
public class CrossLanguageAnalyzerProvider
        extends AbstractIndexAnalyzerProvider<CrossLanguageAnalyzer> {

    private final CrossLanguageAnalyzer analyzer;

    /**
     * Constructs the provider and initializes the underlying analyzer with the bilingual dictionary.
     *
     * @param indexSettings settings for the index
     * @param environment   the OpenSearch environment
     * @param name          the analyzer name as configured in index settings
     * @param settings      additional settings
     */
    public CrossLanguageAnalyzerProvider(
            IndexSettings indexSettings,
            Environment environment,
            String name,
            Settings settings) {
        super(indexSettings, name, settings);
        // Load dictionary once per provider instance
        this.analyzer = new CrossLanguageAnalyzer(BillingualDictionary.loadSafely());
    }

    @Override
    public CrossLanguageAnalyzer get() {
        return analyzer;
    }
}