package com.agenticai.chatbot.service;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class IngestionService {

    private static final Logger log = LoggerFactory.getLogger(IngestionService.class);
    private final VectorStore vectorStore;

    @Value("classpath:docs/knowledge-base.txt")
    private Resource defaultKnowledgeResource;

    public IngestionService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @PostConstruct
    public void loadInitialKnowledge() {
        try {
            if (defaultKnowledgeResource.exists()) {
                TextReader reader = new TextReader(defaultKnowledgeResource);
                reader.getCustomMetadata().put("source", "knowledge-base.txt");
                List<Document> rawDocs = reader.get();
                ingestDocuments(rawDocs);
                log.info("Loaded initial knowledge base into Redis Vector Store.");
            }
        } catch (Exception e) {
            log.warn("Skipped initial knowledge load: {}", e.getMessage());
        }
    }

    public int ingestText(String content, String sourceName) {
        Document doc = new Document(content, Map.of("source", sourceName));
        return ingestDocuments(List.of(doc));
    }

    private int ingestDocuments(List<Document> documents) {
        TokenTextSplitter splitter = TokenTextSplitter.builder()
                .withChunkSize(400)
                .withMinChunkSizeChars(100)
                .withKeepSeparator(true)
                .build();

        List<Document> chunks = splitter.apply(documents);
        vectorStore.add(chunks);
        return chunks.size();
    }
}
