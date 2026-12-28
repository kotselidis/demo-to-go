package tools.jackson.databind;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import togo.web.Json;

public class ObjectMapper {

    public String writeValueAsString(Object value) {
        return Json.write(value);
    }

    public byte[] writeValueAsBytes(Object value) {
        return Json.write(value).getBytes(StandardCharsets.UTF_8);
    }

    public <T> T readValue(String text, Class<T> type) {
        return Json.read(Json.parse(text), type);
    }

    public <T> T readValue(byte[] text, Class<T> type) {
        return readValue(new String(text, StandardCharsets.UTF_8), type);
    }

    public <T> T readValue(InputStream text, Class<T> type) {
        return Json.read(readTree(text), type);
    }

    public JsonNode readTree(String text) {
        return Json.parse(text);
    }

    public JsonNode readTree(byte[] text) {
        return Json.parse(new String(text, StandardCharsets.UTF_8));
    }

    public JsonNode readTree(InputStream text) {
        try {
            return readTree(text.readAllBytes());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public <T> T treeToValue(JsonNode from, Class<T> type) {
        return Json.read(from, type);
    }
}
