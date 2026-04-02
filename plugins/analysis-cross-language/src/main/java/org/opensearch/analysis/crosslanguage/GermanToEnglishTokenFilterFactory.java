package org.opensearch.analysis.crosslanguage;

import org.apache.lucene.analysis.TokenStream;
import org.opensearch.common.settings.Settings;
import org.opensearch.env.Environment;
import org.opensearch.index.IndexSettings;
import org.opensearch.index.analysis.AbstractTokenFilterFactory;

import java.util.List;
import java.util.Map;

/**
 * Factory for creating {@link GermanToEnglishTokenFilter} instances.
 * The bilingual dictionary is loaded once statically and shared across all shards.
 */
public class GermanToEnglishTokenFilterFactory extends AbstractTokenFilterFactory {

    /**
     * Dictionary is loaded once at class load time and shared — thread-safe
     * because BillingualDictionary.loadSafely() returns an unmodifiableMap.
     */
    private static final Map<String, List<String>> DICTIONARY =
            BillingualDictionary.loadSafely();

    /**
     * Constructs the factory. The dictionary is already loaded statically at class init time.
     *
     * @param indexSettings settings for the index
     * @param environment   the OpenSearch environment
     * @param name          the filter name as configured in index settings
     * @param settings      additional settings
     */        
    public GermanToEnglishTokenFilterFactory(
            IndexSettings indexSettings,
            Environment environment,
            String name,
            Settings settings) {
        super(indexSettings, name, settings);
    }

    @Override
    public TokenStream create(TokenStream tokenStream) {
        return new GermanToEnglishTokenFilter(tokenStream, DICTIONARY);
    }
}