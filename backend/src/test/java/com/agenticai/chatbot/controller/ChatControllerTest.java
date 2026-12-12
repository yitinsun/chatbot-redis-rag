package com.agenticai.chatbot.controller;

import com.agenticai.chatbot.config.CorsConfig;
import com.agenticai.chatbot.config.RagConfig;
import com.agenticai.chatbot.service.IngestionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChatControllerTest {

    private ChatClient chatClient;
    private ChatClient.ChatClientRequestSpec requestSpec;
    private ChatClient.CallResponseSpec responseSpec;
    private IngestionService ingestionService;
    private ChatController controller;

    @BeforeEach
    void setUp() {
        chatClient = mock(ChatClient.class);
        requestSpec = mock(ChatClient.ChatClientRequestSpec.class);
        responseSpec = mock(ChatClient.CallResponseSpec.class);
        ingestionService = mock(IngestionService.class);
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user(anyString())).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(responseSpec);
        when(responseSpec.content()).thenReturn("15 minute response");
        controller = new ChatController(chatClient, ingestionService);
    }

    @Test
    void blankMessageIsRejected() {
        var response = controller.chat(new ChatController.ChatRequest("  "));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNull();
        verify(chatClient, never()).prompt();
    }

    @Test
    void chatReturnsReplyAndTimestamp() {
        var response = controller.chat(new ChatController.ChatRequest("What is the SLA?"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().reply()).isEqualTo("15 minute response");
        assertThat(Instant.parse(response.getBody().timestamp())).isNotNull();
        verify(requestSpec).user("What is the SLA?");
    }

    @Test
    void blankIngestContentIsRejected() {
        var response = controller.ingest(new ChatController.IngestRequest("Notes", " "));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsEntry("error", "Content is required");
        verify(ingestionService, never()).ingestText(any(), any());
    }

    @Test
    void ingestReturnsIndexedSourceAndChunks() {
        when(ingestionService.ingestText("Severity-1 is 15 minutes.", "Notes")).thenReturn(2);

        var response = controller.ingest(new ChatController.IngestRequest("Notes", "Severity-1 is 15 minutes."));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsEntry("status", "indexed")
                .containsEntry("source", "Notes")
                .containsEntry("chunks", 2);
    }

    @Test
    void blankTitleBecomesUserNote() {
        when(ingestionService.ingestText(anyString(), startsWith("user-note-"))).thenReturn(1);

        var response = controller.ingest(new ChatController.IngestRequest("  ", "A fact"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat((String) response.getBody().get("source")).startsWith("user-note-");
    }

    @Test
    void corsAllowsFrontendOrigin() {
        OpenCorsRegistry registry = new OpenCorsRegistry();
        new CorsConfig().addCorsMappings(registry);

        CorsConfiguration config = registry.mappings().get("/api/**");
        assertThat(config).isNotNull();
        assertThat(config.getAllowedOrigins()).containsExactly("http://localhost:5173");
        assertThat(config.getAllowedMethods()).contains("GET", "POST", "OPTIONS");
    }

    private static final class OpenCorsRegistry extends CorsRegistry {
        private Map<String, CorsConfiguration> mappings() {
            return getCorsConfigurations();
        }
    }

    @Test
    void ragConfigBuildsChatClientWithAdvisor() {
        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        ChatClient built = mock(ChatClient.class);
        when(builder.defaultSystem(anyString())).thenReturn(builder);
        when(builder.defaultAdvisors(any(Advisor.class))).thenReturn(builder);
        when(builder.build()).thenReturn(built);

        ChatClient result = new RagConfig().chatClient(builder, mock(VectorStore.class));

        assertThat(result).isSameAs(built);
        verify(builder).defaultAdvisors(any(Advisor.class));
    }

    @Test
    void nullMessageIsRejected() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        try {
            var response = controller.chat(new ChatController.ChatRequest(null));
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            verify(chatClient, never()).prompt();
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
    }
}
