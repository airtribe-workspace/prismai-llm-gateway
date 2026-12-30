package com.prismai.gateway.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prismai.gateway.service.ChatGatewayService;
import com.prismai.gateway.service.ChatGatewayService.ChatStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.stream.Stream;

@Component
public class ChatStreamWriter {
    private static final Logger log = LoggerFactory.getLogger(ChatStreamWriter.class);
    private static final String DONE = "[DONE]";

    private final ChatGatewayService gateway;
    private final ObjectMapper mapper;

    public ChatStreamWriter(ChatGatewayService gateway, ObjectMapper mapper) {
        this.gateway = gateway;
        this.mapper = mapper;
    }

    public void write(ChatStream stream, OutputStream output) throws IOException {
        int promptTokens = 0;
        int completionTokens = 0;
        try (Stream<String> frames = stream.frames().toStream(1)) {
            for (Iterator<String> iterator = frames.iterator(); iterator.hasNext(); ) {
                String frame = iterator.next();
                if (DONE.equals(frame.trim())) {
                    continue;
                }
                JsonNode usage = usageOf(frame);
                promptTokens = usage.path("prompt_tokens").asInt(promptTokens);
                completionTokens = usage.path("completion_tokens").asInt(completionTokens);
                send(output, frame);
            }
        } catch (IOException | RuntimeException ex) {
            log.warn("Stream terminated: provider={} cause={}", stream.provider(), ex.getClass().getSimpleName());
            gateway.failStream(stream);
            sendFailure(output);
            return;
        }
        gateway.completeStream(stream, promptTokens, completionTokens);
        send(output, DONE);
    }

    private void sendFailure(OutputStream output) {
        try {
            send(output, mapper.writeValueAsString(ApiError.of("Upstream stream failed", "stream_error")));
            send(output, DONE);
        } catch (IOException ex) {
            log.debug("Client disconnected before the stream failure was reported");
        }
    }

    private JsonNode usageOf(String frame) throws JsonProcessingException {
        return mapper.readTree(frame).path("usage");
    }

    private void send(OutputStream output, String data) throws IOException {
        output.write(("data: " + data + "\n\n").getBytes(StandardCharsets.UTF_8));
        output.flush();
    }
}
