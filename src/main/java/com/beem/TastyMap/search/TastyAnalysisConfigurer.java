package com.beem.TastyMap.search;

import org.hibernate.search.backend.lucene.analysis.LuceneAnalysisConfigurationContext;
import org.hibernate.search.backend.lucene.analysis.LuceneAnalysisConfigurer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component("tastyAnalysisConfigurer")
public class TastyAnalysisConfigurer implements LuceneAnalysisConfigurer {

    private final String synonyms;

    public TastyAnalysisConfigurer(
            @Value("${tastymap.search.synonyms:search/synonyms.txt}") String synonyms
    ) {
        this.synonyms = synonyms;
    }

    @Override
    public void configure(LuceneAnalysisConfigurationContext context) {
        context.analyzer("tasty_index").custom()
                .tokenizer("standard")
                .charFilter("patternReplace")
                .param("pattern", "[İIı]")
                .param("replacement", "i")
                .charFilter("patternReplace")
                .param("pattern", "_")
                .param("replacement", " ")
                .tokenFilter("lowercase")
                .tokenFilter("asciiFolding");

        context.analyzer("tasty_search").custom()
                .tokenizer("standard")
                .charFilter("patternReplace")
                .param("pattern", "[İIı]")
                .param("replacement", "i")
                .charFilter("patternReplace")
                .param("pattern", "_")
                .param("replacement", " ")
                .tokenFilter("lowercase")
                .tokenFilter("asciiFolding")
                .tokenFilter("synonymGraph")
                .param("synonyms", synonyms)
                .param("ignoreCase", "true")
                .param("expand", "true");
    }
}