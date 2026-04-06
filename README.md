# OpenSearch Cross-Language Analysis Plugin

A custom OpenSearch plugin that enables **Cross-Language Information Retrieval (CLIR)** — index documents in German or English and search across both languages seamlessly. Type a query in German, get matching English results. Type in English, get matching German results.

---

## Use Case

Imagine you have a movie database with descriptions written in English. A German-speaking user searches for **"Aktion Explosionen Held"** (action, explosions, hero). Without this plugin, they get zero results because OpenSearch doesn't understand German. With this plugin, the German query terms are automatically expanded to their English equivalents at search time — so the user finds exactly what they're looking for.

### Real Example

| User types (German) | Plugin expands to (English) | Matches English document |
|---|---|---|
| `Aktion` | `action` | "Die Hard — action packed hero cop" |
| `Explosionen` | `explosion` | "Mad Max — massive explosions" |
| `Held` | `hero` | "John Wick — skilled assassin hero" |

The German query **"Aktion Explosionen Held"** returns English movie results — with no translation API, no external service, fully offline.

---

## How It Works

At **index time**, German tokens are expanded to include their English translations at the same Lucene position (positionIncrement=0), which Lucene treats as synonyms.

At **query time**, the same analyzer expands German query terms to English — so they match English-indexed documents.

```
Index:  "Die Hard — action hero cop with explosions"
        → tokens: [action, hero, cop, explosion]

Query:  "Aktion Held"
        → expands to: [aktion, action, held, hero]
        → matches "action" and "hero" in index → Die Hard returned ✓
```

### Analysis Pipeline

```
Input Text
    ↓ StandardTokenizer      (splits into word tokens)
    ↓ LowerCaseFilter        (normalizes to lowercase)
    ↓ GermanNormalizationFilter  (ü→u, ö→o, ä→a, ß→ss)
    ↓ GermanToEnglishTokenFilter (expands German→English via dictionary)
    ↓ StopFilter             (removes English stopwords)
    ↓
Final Tokens (German + English at same positions)
```

---

## Prerequisites

### 1. Install Java 21

```bash
# Install via Homebrew (Mac)
brew install openjdk@21

# Add to PATH permanently
echo 'export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home' >> ~/.zshrc
echo 'export PATH=$JAVA_HOME/bin:$PATH' >> ~/.zshrc

# Apply changes
source ~/.zshrc

# Verify
java -version
# Expected: openjdk version "21.x.x"
```

### 2. OpenSearch 3.7.0+ Running Locally

This plugin is built for **OpenSearch 3.7.0-SNAPSHOT** with Lucene 10.4. You need a running OpenSearch node on `localhost:9200`.

Verify your node is running:

```bash
curl localhost:9200
# Expected: {"name":"...","version":{"number":"3.7.0-SNAPSHOT",...}}
```

---

## Plugin File Structure

```
plugins/analysis-cross-language/
├── build.gradle
└── src/
    └── main/
        ├── java/org/opensearch/analysis/crosslanguage/
        │   ├── CrossLanguageAnalysisPlugin.java       ← Plugin entry point
        │   ├── CrossLanguageAnalyzer.java              ← Full analysis pipeline
        │   ├── CrossLanguageAnalyzerProvider.java      ← OpenSearch analyzer provider
        │   ├── GermanToEnglishTokenFilter.java         ← Core token expansion logic
        │   ├── GermanToEnglishTokenFilterFactory.java  ← Token filter factory
        │   └── BillingualDictionary.java               ← Dictionary loader
        └── resources/
            ├── plugin-descriptor.properties
            └── dictionaries/
                └── de-en.txt                           ← German→English dictionary
```

---

## Build the Plugin

```bash
# From your OpenSearch fork root
cd /path/to/OpenSearch

# Set Java 21
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
export PATH=$JAVA_HOME/bin:$PATH

# Build
./gradlew :plugins:analysis-cross-language:assemble

# Output zip location:
# plugins/analysis-cross-language/build/distributions/analysis-cross-language-3.7.0-SNAPSHOT.zip
```

---

## Install the Plugin

```bash
# Stop the running OpenSearch node
pkill -f opensearch

# Navigate to your OpenSearch distribution (Mac Apple Silicon)
cd distribution/archives/darwin-arm64-tar/build/install/opensearch-3.7.0-SNAPSHOT

# Remove old version if exists
bin/opensearch-plugin remove analysis-cross-language

# Install new build
bin/opensearch-plugin install \
  file:///path/to/OpenSearch/plugins/analysis-cross-language/build/distributions/analysis-cross-language-3.7.0-SNAPSHOT.zip

# Restart OpenSearch
bin/opensearch -Ediscovery.type=single-node
```

Verify the plugin is loaded:

```bash
curl -X GET "localhost:9200/_cat/plugins?v"
# Expected:
# name         component               version
# <node-name>  analysis-cross-language 3.7.0-SNAPSHOT
```

---

## Setup & Usage

### Step 1 — Create an Index with the Cross-Language Analyzer

```bash
curl -X PUT "localhost:9200/movies" \
-H 'Content-Type: application/json' \
-d '{
  "settings": {
    "analysis": {
      "analyzer": {
        "cross_language": { "type": "cross_language" }
      }
    }
  },
  "mappings": {
    "properties": {
      "title":    { "type": "text", "analyzer": "cross_language" },
      "content":  { "type": "text", "analyzer": "cross_language" },
      "language": { "type": "keyword" }
    }
  }
}'
```

### Step 2 — Index English Movie Documents

```bash
curl -X POST "localhost:9200/movies/_doc/1" \
-H 'Content-Type: application/json' \
-d '{
  "title": "Die Hard",
  "content": "A hero cop fights terrorists in a building filled with explosions and action chase scenes",
  "language": "en"
}'

curl -X POST "localhost:9200/movies/_doc/2" \
-H 'Content-Type: application/json' \
-d '{
  "title": "Mad Max Fury Road",
  "content": "Action packed chase scenes with massive explosions in a post-apocalyptic world",
  "language": "en"
}'

curl -X POST "localhost:9200/movies/_doc/3" \
-H 'Content-Type: application/json' \
-d '{
  "title": "John Wick",
  "content": "A skilled assassin and detective fight through intense action shootout scenes",
  "language": "en"
}'

curl -X POST "localhost:9200/movies/_doc/4" \
-H 'Content-Type: application/json' \
-d '{
  "title": "The Notebook",
  "content": "A romantic story about two young people falling in love and their journey together",
  "language": "en"
}'
```

### Step 3 — Search in German, Get English Results

```bash
curl -X GET "localhost:9200/movies/_search" \
-H 'Content-Type: application/json' \
-d '{
  "query": {
    "multi_match": {
      "query": "Aktion Explosionen Held",
      "fields": ["title", "content"]
    }
  },
  "_source": ["title", "content", "language"]
}' | python3 -m json.tool
```

**Expected Result:**

```json
{
  "hits": {
    "total": { "value": 3, "relation": "eq" },
    "hits": [
      {
        "_score": 2.1,
        "_source": {
          "title": "Die Hard",
          "content": "A hero cop fights terrorists in a building filled with explosions and action chase scenes",
          "language": "en"
        }
      },
      {
        "_score": 1.8,
        "_source": {
          "title": "Mad Max Fury Road",
          "content": "Action packed chase scenes with massive explosions in a post-apocalyptic world",
          "language": "en"
        }
      },
      {
        "_score": 0.9,
        "_source": {
          "title": "John Wick",
          "content": "A skilled assassin and detective fight through intense action shootout scenes",
          "language": "en"
        }
      }
    ]
  }
}
```

**The Notebook is excluded** because it has no `action`, `explosion`, or `hero` tokens.

**Scoring explanation:**
- **Die Hard** scores highest — matches all 3 expanded terms (action + explosion + hero)
- **Mad Max** scores second — matches action + explosion
- **John Wick** scores third — matches action only

---

### Verify Token Expansion

See exactly how the German query is expanded at analysis time:

```bash
curl -X GET "localhost:9200/movies/_analyze" \
-H 'Content-Type: application/json' \
-d '{
  "analyzer": "cross_language",
  "text": "Aktion Explosionen Held"
}' | python3 -m json.tool
```

**Expected tokens:**

```json
{
  "tokens": [
    { "token": "aktion",     "position": 0 },
    { "token": "action",     "position": 0 },
    { "token": "explosionen","position": 1 },
    { "token": "explosion",  "position": 1 },
    { "token": "held",       "position": 2 },
    { "token": "hero",       "position": 2 }
  ]
}
```

German and English tokens share the **same position** — this is the synonym trick that makes cross-language matching work.

---

## Dictionary Configuration

The dictionary lives at:

```
src/main/resources/dictionaries/de-en.txt
```

Format — one mapping per line:

```
# Comments start with #
germanword=englishword
```

A German word can map to multiple English words using repeated keys:

```
actionfilm=action
actionfilm=movie
aktion=action
aktionsfilm=action movie
```

After editing the dictionary, **rebuild and reinstall** the plugin for changes to take effect.

---

## Extending the Dictionary

To add more vocabulary, edit `de-en.txt` and add entries. After `GermanNormalizationFilter`, umlauts are normalized — so add dictionary keys in their normalized form:

| Original German | Normalized key to use in dictionary |
|---|---|
| läuft | lauft |
| Mädchen | madchen |
| Straße | strasse |
| Höhle | hohle |

---

## Registered Components

| Component | Type | Name in OpenSearch |
|---|---|---|
| `CrossLanguageAnalysisPlugin` | Plugin | — |
| `CrossLanguageAnalyzer` | Analyzer | `cross_language` |
| `GermanToEnglishTokenFilter` | Token Filter | `de_en_bridge` |

Use the token filter standalone in a custom analyzer:

```json
{
  "settings": {
    "analysis": {
      "analyzer": {
        "my_custom": {
          "type": "custom",
          "tokenizer": "standard",
          "filter": ["lowercase", "de_en_bridge"]
        }
      }
    }
  }
}
```

---

## Compatibility

| Component | Version |
|---|---|
| OpenSearch | 3.7.0-SNAPSHOT |
| Lucene | 10.4.0 |
| Java | 21 |
| Gradle | 9.4.0 |
| macOS | Apple Silicon (darwin-arm64) |
