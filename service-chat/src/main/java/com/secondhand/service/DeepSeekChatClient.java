package com.secondhand.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.secondhand.config.AiDeepseekProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 直接调用 DeepSeek OpenAI 兼容 /v1/chat/completions，不依赖 Spring AI。
 */
@Service
public class DeepSeekChatClient {

    private static final Logger log = LoggerFactory.getLogger(DeepSeekChatClient.class);

    private final AiDeepseekProperties props;
    private final ObjectMapper objectMapper;
    private final Environment environment;
    private RestClient restClient;

    public DeepSeekChatClient(AiDeepseekProperties props, ObjectMapper objectMapper, Environment environment) {
        this.props = props;
        this.objectMapper = objectMapper;
        this.environment = environment;
    }

    private synchronized RestClient client() {
        if (restClient == null) {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(10_000);
            factory.setReadTimeout(Math.max(3000, props.getTimeoutMs()));
            String base = props.getBaseUrl();
            if (base.endsWith("/")) {
                base = base.substring(0, base.length() - 1);
            }
            restClient = RestClient.builder()
                    .baseUrl(base)
                    .requestFactory(factory)
                    .build();
        }
        return restClient;
    }

    /**
     * @param messages OpenAI 格式：system / user / assistant
     * @return 助手正文，失败返回 null
     */
    public String complete(List<Map<String, String>> messages) {
        if (!props.isEnabled()) {
            return null;
        }
        String key = resolveApiKey();
        if (!StringUtils.hasText(key)) {
            log.warn("DeepSeek: api key 未配置，跳过调用（请在运行环境设置 DEEPSEEK_API_KEY，或配置 ai.deepseek.api-key）");
            return null;
        }

        ObjectNode body = buildChatRequestBody(messages);

        try {
            String raw = client().post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + key)
                    .body(body.toString())
                    .retrieve()
                    .body(String.class);
            if (raw == null) {
                return null;
            }
            JsonNode root = objectMapper.readTree(raw);
            JsonNode err = root.path("error");
            if (!err.isMissingNode() && err.path("message").isTextual()) {
                log.warn("DeepSeek API error: {}", err.path("message").asText());
                return null;
            }
            JsonNode choice = root.path("choices");
            if (!choice.isArray() || choice.isEmpty()) {
                log.warn("DeepSeek: empty choices");
                return null;
            }
            String content = choice.get(0).path("message").path("content").asText(null);
            if (content == null || content.isBlank()) {
                return null;
            }
            return content.trim();
        } catch (RestClientException e) {
            log.warn("DeepSeek HTTP 调用失败: {}", e.getMessage());
            return null;
        } catch (Exception e) {
            log.warn("DeepSeek 解析失败", e);
            return null;
        }
    }

    /**
     * 流式调用（OpenAI 兼容 SSE），每收到增量正文即回调（参数为当前累积全文）。
     *
     * @return 最终完整正文；失败返回 null
     */
    public String streamComplete(List<Map<String, String>> messages, Consumer<String> onAccumulated) {
        if (!props.isEnabled()) {
            return null;
        }
        String key = resolveApiKey();
        if (!StringUtils.hasText(key)) {
            log.warn("DeepSeek: api key 未配置，跳过流式调用");
            return null;
        }
        if (!props.isStreamEnabled()) {
            return null;
        }

        ObjectNode body = buildChatRequestBody(messages);
        body.put("stream", true);

        String base = props.getBaseUrl();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        URI uri = URI.create(base + "/chat/completions");
        int streamTimeout = Math.max(30_000, props.getStreamTimeoutMs());

        HttpRequest request = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(Duration.ofMillis(streamTimeout))
                .header("Content-Type", "application/json")
                .header("Accept", "text/event-stream")
                .header("Authorization", "Bearer " + key)
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                .build();

        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(15))
                .build();

        try {
            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String errBody = new String(response.body().readAllBytes(), StandardCharsets.UTF_8);
                log.warn("DeepSeek 流式 HTTP {}: {}", response.statusCode(), errBody.length() > 500 ? errBody.substring(0, 500) : errBody);
                return null;
            }
            StringBuilder accumulated = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.isEmpty()) {
                        continue;
                    }
                    if (!line.startsWith("data:")) {
                        continue;
                    }
                    String data = line.substring(5).trim();
                    if ("[DONE]".equals(data)) {
                        break;
                    }
                    JsonNode node;
                    try {
                        node = objectMapper.readTree(data);
                    } catch (Exception parseEx) {
                        log.debug("DeepSeek SSE 跳过非 JSON 行: {}", data.length() > 120 ? data.substring(0, 120) : data);
                        continue;
                    }
                    JsonNode err = node.path("error");
                    if (!err.isMissingNode() && err.path("message").isTextual()) {
                        log.warn("DeepSeek 流式 API error: {}", err.path("message").asText());
                        return null;
                    }
                    JsonNode choices = node.path("choices");
                    if (!choices.isArray() || choices.isEmpty()) {
                        continue;
                    }
                    JsonNode delta = choices.get(0).path("delta");
                    String piece = delta.path("content").asText("");
                    if (piece.isEmpty()) {
                        continue;
                    }
                    accumulated.append(piece);
                    try {
                        onAccumulated.accept(accumulated.toString());
                    } catch (Exception cb) {
                        log.warn("DeepSeek 流式回调异常: {}", cb.getMessage());
                    }
                }
            }
            String result = accumulated.toString().trim();
            return result.isEmpty() ? null : result;
        } catch (Exception e) {
            log.warn("DeepSeek 流式调用失败: {}", e.getMessage());
            return null;
        }
    }

    private ObjectNode buildChatRequestBody(List<Map<String, String>> messages) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("model", props.getModel());
        body.put("temperature", props.getTemperature());
        body.put("max_tokens", props.getMaxTokens());
        ArrayNode arr = body.putArray("messages");
        for (Map<String, String> m : messages) {
            ObjectNode one = arr.addObject();
            one.put("role", m.get("role"));
            one.put("content", m.get("content"));
        }
        return body;
    }

    /**
     * 优先使用 Nacos/配置文件中的 ai.deepseek.api-key；
     * 占位符未解析或为空时，回退到环境变量 DEEPSEEK_API_KEY（IDEA Run Configuration 等）。
     */
    private String resolveApiKey() {
        String k = props.getApiKey();
        if (StringUtils.hasText(k)) {
            return k.trim();
        }
        k = environment.getProperty("DEEPSEEK_API_KEY");
        if (StringUtils.hasText(k)) {
            return k.trim();
        }
        k = System.getenv("DEEPSEEK_API_KEY");
        if (StringUtils.hasText(k)) {
            return k.trim();
        }
        k = environment.getProperty("ai.deepseek.api-key");
        return StringUtils.hasText(k) ? k.trim() : "";
    }
}
