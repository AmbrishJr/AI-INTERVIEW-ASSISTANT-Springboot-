package com.aicoach;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.aicoach.exception.AiInvalidResponseException;
import com.aicoach.service.AiJsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class AiJsonParserTest {

    private final AiJsonParser parser = new AiJsonParser(new ObjectMapper());

    @Test
    void parsesFencedJson() {
        JsonNode node = parser.parse("""
                ```json
                {"summary":"Concise","impact":"High"}
                ```
                """);
        assertEquals("Concise", node.get("summary").asText());
        assertEquals("High", node.get("impact").asText());
    }

    @Test
    void parsesProseWrappedJson() {
        JsonNode node = parser.parse("Here is the analysis:\n{\"explanation\":\"Clear\",\"confidence\":85}\nHope that helps!");
        assertEquals("Clear", node.get("explanation").asText());
        assertEquals(85, node.get("confidence").asInt());
    }

    @Test
    void throwsOnInvalidReply() {
        assertThrows(AiInvalidResponseException.class, () -> parser.parse("No JSON here at all"));
        assertThrows(AiInvalidResponseException.class, () -> parser.parse("{broken json"));
    }
}
