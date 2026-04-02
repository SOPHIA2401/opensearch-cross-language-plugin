package org.opensearch.analysis.crosslanguage;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Loads the German-to-English bilingual dictionary from the plugin's classpath resource.
 * The dictionary file is located at {@code /dictionaries/de-en.txt}.
 */
public final class BillingualDictionary {

    private BillingualDictionary() {}

    /**
     * Loads /dictionaries/de-en.txt from the plugin JAR classpath.
     * Format per line:  germanword=englishword
     * Lines starting with # are comments. One german word can map to multiple english words
     * by repeating the key on separate lines.
     */
    public static Map<String, List<String>> load() throws IOException {
        Map<String, List<String>> dict = new HashMap<>();

        try (InputStream is = BillingualDictionary.class
                .getResourceAsStream("/dictionaries/de-en.txt")) {

            if (is == null) {
                throw new IOException("Dictionary file not found: /dictionaries/de-en.txt");
            }

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(is, StandardCharsets.UTF_8))) {

                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) continue;

                    String[] parts = line.split("=", 2);
                    if (parts.length == 2) {
                        String german  = parts[0].trim().toLowerCase(Locale.GERMAN);
                        String english = parts[1].trim().toLowerCase(Locale.ENGLISH);
                        dict.computeIfAbsent(german, k -> new ArrayList<>()).add(english);
                    }
                }
            }
        }
        return Collections.unmodifiableMap(dict);
    }

    /** Safe loader — wraps IOException so it can be called from static initializers */
    public static Map<String, List<String>> loadSafely() {
        try {
            return load();
        } catch (IOException e) {
            throw new RuntimeException("Failed to load German→English dictionary", e);
        }
    }
}