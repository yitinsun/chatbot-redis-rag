package com.agenticai.chatbot.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IngestionServiceTest {

    private VectorStore vectorStore;
    private IngestionService service;

    @BeforeEach
    void setUp() {
        vectorStore = mock(VectorStore.class);
        service = new IngestionService(vectorStore);
    }

    @Test
    void classpathSeedIsIndexedWithSourceName() {
        ReflectionTestUtils.setField(service, "defaultKnowledgeResource", new ClassPathResource("docs/knowledge-base.txt"));

        service.loadInitialKnowledge();

        @SuppressWarnings("unchecked")
        var captor = org.mockito.ArgumentCaptor.forClass(List.class);
        verify(vectorStore).add(captor.capture());
        @SuppressWarnings("unchecked")
        List<Document> chunks = captor.getValue();
        assertThat(chunks).isNotEmpty();
        assertThat(chunks).allSatisfy(doc -> assertThat(doc.getMetadata()).containsEntry("source", "knowledge-base.txt"));
    }

    @Test
    void missingSeedDoesNotAdd() {
        Resource missing = mock(Resource.class);
        when(missing.exists()).thenReturn(false);
        ReflectionTestUtils.setField(service, "defaultKnowledgeResource", missing);

        service.loadInitialKnowledge();

        verify(vectorStore, never()).add(anyList());
    }

    @Test
    void seedReadFailureIsSkipped() throws IOException {
        Resource broken = mock(Resource.class);
        when(broken.exists()).thenReturn(true);
        when(broken.getInputStream()).thenThrow(new IOException("unreadable"));
        when(broken.getFilename()).thenReturn("knowledge-base.txt");
        ReflectionTestUtils.setField(service, "defaultKnowledgeResource", broken);

        service.loadInitialKnowledge();

        verify(vectorStore, never()).add(anyList());
    }

    @Test
    void ingestTextStoresChunksWithSource() {
        ReflectionTestUtils.setField(service, "defaultKnowledgeResource", new ByteArrayResource(new byte[0]) {
            @Override
            public boolean exists() {
                return false;
            }
        });

        int count = service.ingestText("hello", "Q4");

        @SuppressWarnings("unchecked")
        var captor = org.mockito.ArgumentCaptor.forClass(List.class);
        verify(vectorStore).add(captor.capture());
        @SuppressWarnings("unchecked")
        List<Document> chunks = captor.getValue();
        assertThat(count).isEqualTo(chunks.size());
        assertThat(chunks).allSatisfy(doc -> assertThat(doc.getMetadata()).containsEntry("source", "Q4"));
    }
}
