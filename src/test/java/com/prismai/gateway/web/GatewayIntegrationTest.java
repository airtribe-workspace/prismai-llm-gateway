package com.prismai.gateway.web;

import com.prismai.gateway.domain.RequestLog;
import com.prismai.gateway.repository.RequestLogRepository;
import com.prismai.gateway.service.RateLimitService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Limit;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.net.URI;

import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GatewayIntegrationTest {
    private static final StubProvider ALPHA = new StubProvider();
    private static final StubProvider BETA = new StubProvider();
    private static final String SEARCH_KEY = "prism-sk-search-1a2b3c";
    private static final String RESEARCH_KEY = "prism-sk-research-4d5e6f";
    private static final String FREE_KEY = "prism-sk-free-7g8h9i";
    private static final String BUDGET_KEY = "prism-sk-budget-0j1k2l";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private RequestLogRepository logs;
    @MockitoBean
    private RateLimitService rateLimits;

    @DynamicPropertySource
    static void providers(DynamicPropertyRegistry registry) {
        registry.add("ALPHA_BASE_URL", ALPHA::baseUrl);
        registry.add("BETA_BASE_URL", BETA::baseUrl);
    }

    @BeforeEach
    void resetProviders() {
        ALPHA.reset();
        BETA.reset();
    }

    @Test
    void completesAndMetersRequest() throws Exception {
        chat(RESEARCH_KEY, "fast", "What is a message queue?")
                .andExpect(status().isOk())
                .andExpect(header().string("x-prism-provider", "alpha/alpha-small"))
                .andExpect(header().string("x-prism-cache", "miss"))
                .andExpect(header().string("x-prism-fallback", "false"))
                .andExpect(header().string("x-prism-cost-usd", "0.0007500000"));

        RequestLog entry = latest(RESEARCH_KEY);
        assertEquals("ok", entry.getStatus());
        assertEquals("alpha", entry.getResolvedProvider());
        assertEquals(1000, entry.getPromptTokens());
    }

    @Test
    void routesAutoAliasByDifficulty() throws Exception {
        chat(RESEARCH_KEY, "auto", "Prove that the square root of 2 is irrational")
                .andExpect(header().string("x-prism-provider", "alpha/alpha-large"));
        chat(RESEARCH_KEY, "auto", "What is the capital of France?")
                .andExpect(header().string("x-prism-provider", "alpha/alpha-small"));
    }

    @Test
    void cachesPerTenant() throws Exception {
        String prompt = "How do I reset a forgotten password?";
        chat(SEARCH_KEY, "fast", prompt).andExpect(header().string("x-prism-cache", "miss"));
        chat(SEARCH_KEY, "fast", prompt).andExpect(header().string("x-prism-cache", "hit"))
                .andExpect(header().string("x-prism-cost-usd", "0"));
        chat(FREE_KEY, "fast", prompt).andExpect(header().string("x-prism-cache", "miss"));
        assertEquals(2, ALPHA.calls());
    }

    @Test
    void doesNotCacheConversations() throws Exception {
        String body = """
                {"model":"fast","messages":[{"role":"system","content":"Be brief"},{"role":"user","content":"Explain caching"}]}
                """;
        for (int i = 0; i < 2; i++) {
            send(SEARCH_KEY, body).andExpect(status().isOk()).andExpect(header().string("x-prism-cache", "miss"));
        }
    }

    @Test
    void retriesThenFallsBackWhenPrimaryIsDown() throws Exception {
        ALPHA.respondWith(503);
        chat(RESEARCH_KEY, "fast", "Fallback please")
                .andExpect(status().isOk())
                .andExpect(header().string("x-prism-provider", "beta/beta-small"))
                .andExpect(header().string("x-prism-fallback", "true"));
        assertEquals(3, ALPHA.calls());
        assertEquals(3, latest(RESEARCH_KEY).getRetries());
    }

    @Test
    void doesNotRetryClientErrorsAndReportsTotalFailure() throws Exception {
        ALPHA.respondWith(400);
        BETA.respondWith(400);
        chat(RESEARCH_KEY, "fast", "Rejected upstream")
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error.code").value("upstream_error"));
        assertEquals(1, ALPHA.calls());
        assertEquals(1, BETA.calls());
        assertEquals("upstream_error", latest(RESEARCH_KEY).getStatus());
    }

    @Test
    void rejectsRequestsOverBudget() throws Exception {
        chat(BUDGET_KEY, "fast", "First request").andExpect(status().isOk());
        chat(BUDGET_KEY, "fast", "Second request")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code").value("budget_exceeded"));
        assertEquals("rejected_budget_exceeded", latest(BUDGET_KEY).getStatus());
    }

    @Test
    void enforcesKeysAllowlistAndValidation() throws Exception {
        chat("unknown", "fast", "Hello").andExpect(status().isUnauthorized());
        chat(SEARCH_KEY, "smart", "Hello").andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("model_not_allowed"));
        send(SEARCH_KEY, "{\"model\":\"fast\",\"messages\":[]}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.type").value("invalid_request_error"));
        send(SEARCH_KEY, "{\"model\":\"fast\",\"messages\":[null]}").andExpect(status().isBadRequest());
    }

    @Test
    void reportsUnavailableWhenRateLimiterIsDown() throws Exception {
        doThrow(new RedisConnectionFailureException("down")).when(rateLimits).admit(any());
        chat(RESEARCH_KEY, "fast", "Hello").andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error.code").value("service_unavailable"));
    }

    @Test
    void streamsFramesWithSingleTerminatorAndMetersUsage() throws Exception {
        String body = streamed(RESEARCH_KEY);
        assertTrue(body.contains("\"content\":\"Hi\""));
        assertEquals(1, body.split("data: \\[DONE]", -1).length - 1);
        RequestLog entry = latest(RESEARCH_KEY);
        assertEquals("ok", entry.getStatus());
        assertEquals(1000, entry.getCompletionTokens());
    }

    @Test
    void recordsFailedStreams() throws Exception {
        ALPHA.truncateStream();
        assertTrue(streamed(RESEARCH_KEY).contains("stream_error"));
        assertEquals("stream_error", latest(RESEARCH_KEY).getStatus());
    }

    @Test
    void protectsAdminEndpoints() throws Exception {
        for (String path : new String[]{"/admin/logs", "/admin/usage?key=x", "/admin/cache/stats", "/%61dmin/logs"}) {
            mvc.perform(get(URI.create(path))).andExpect(status().isUnauthorized());
        }
        mvc.perform(get("/admin/logs").header("X-Prism-Admin-Token", "wrong")).andExpect(status().isUnauthorized());
        mvc.perform(get("/admin/usage").param("key", SEARCH_KEY).header("X-Prism-Admin-Token", "test-token"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.cost_usd").exists());
        mvc.perform(get("/admin/logs").param("limit", "1").header("X-Prism-Admin-Token", "test-token"))
                .andExpect(status().isOk());
        mvc.perform(get("/admin/cache/stats").header("X-Prism-Admin-Token", "test-token"))
                .andExpect(jsonPath("$.hit_rate").exists());
    }

    @Test
    void servesConsoleProbesAndSafeHeaders() throws Exception {
        for (String path : new String[]{"/index.html", "/app.js", "/styles.css", "/actuator/health/liveness",
                "/actuator/health/readiness"}) {
            mvc.perform(get(path)).andExpect(status().isOk()).andExpect(header().exists("Content-Security-Policy"));
        }
        mvc.perform(get("/unknown").header("X-Correlation-Id", "abc-123")).andExpect(status().isNotFound())
                .andExpect(header().string("X-Correlation-Id", "abc-123"));
        mvc.perform(get("/unknown").header("X-Correlation-Id", "bad id!"))
                .andExpect(header().string("X-Correlation-Id", not("bad id!")));
    }

    private ResultActions chat(String key, String model, String prompt) throws Exception {
        return send(key, "{\"model\":\"%s\",\"messages\":[{\"role\":\"user\",\"content\":\"%s\"}]}".formatted(model, prompt));
    }

    private ResultActions send(String key, String body) throws Exception {
        return mvc.perform(post("/v1/chat/completions").header("Authorization", "Bearer " + key)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String streamed(String key) throws Exception {
        return send(key,
                "{\"model\":\"fast\",\"stream\":true,\"messages\":[{\"role\":\"user\",\"content\":\"Hi\"}]}")
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private RequestLog latest(String key) {
        return logs.findByVirtualKeyOrderByCreatedAtDesc(key, Limit.of(1)).getFirst();
    }
}
