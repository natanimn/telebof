package io.github.natanimn.telebof;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import io.github.natanimn.telebof.exceptions.InvalidResponseException;
import io.github.natanimn.telebof.log.BotLog;
import io.github.natanimn.telebof.types.updates.Update;

import java.io.IOException;
import java.io.StringReader;

import java.lang.reflect.Type;
import java.util.List;

/**
 * A Utility class
 * @author Natanim
 * @since March 3, 2025
 * @version 0.9
 */
abstract public class Util {
    static Gson gson = new Gson();

    public static boolean isCommand(String text) {
        if (text == null) return false;
        return text.startsWith("/");
    }

    public static String extractCommand(String text) {
        if (isCommand(text)) {
            try {
                String command;
                if (text.contains("@")) {
                    command = text.split("@")[0].split("/")[1];
                } else {
                    command = text.split("/")[1];
                }
                return command.split(" ")[0];

            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }

    public static String extractText(String text) {
        if (isCommand(text)) {
            String[] smart = text.split(" ");
            int len = smart.length;
            if (len == 1) return null;
            List<String> smarts = List.of(smart);
            return String.join(" ", smarts.subList(1, len));
        }
        return null;
    }

    public static String escapeHtml(String text) {
        if (text == null)
            return null;
        else return text
                .replace("&", "&amp;")
                .replace(">", "&gt;")
                .replace("<", "&lt;");

    }


    private static final int MAX_JSON_DEPTH = 96;
    private static final Type UPDATES_TYPE = new TypeToken<List<Update>>() {}.getType();

    public static <T> ApiResponse<T> parseApiResponse(String json, Type type) {
        return parseApiResponse(json, type, null);
    }

    public static <T> ApiResponse<T> parseApiResponse(String json, Type type, String secret) {
        try {
            JsonObject envelope = parseJson(json).getAsJsonObject();
            JsonElement ok = envelope.get("ok");
            if (ok == null || !ok.isJsonPrimitive() || !ok.getAsJsonPrimitive().isBoolean())
                throw new InvalidResponseException("Bot API response lacks a boolean ok field");
            if (ok.getAsBoolean()) {
                JsonElement result = envelope.get("result");
                if (result == null || result.isJsonNull())
                    throw new InvalidResponseException("Bot API response lacks a result");
                if ((type == Boolean.class || type == boolean.class)
                        && (!result.isJsonPrimitive() || !result.getAsJsonPrimitive().isBoolean()))
                    throw new InvalidResponseException("Bot API result is not a boolean");
                if (type.equals(UPDATES_TYPE))
                    envelope.add("result", normalizeUpdates(result.getAsJsonArray()));
            } else {
                envelope.remove("result");
                JsonElement code = envelope.get("error_code");
                if (code == null || !code.isJsonPrimitive() || !code.getAsJsonPrimitive().isNumber())
                    throw new InvalidResponseException("Bot API error lacks an error code");
                if (code.getAsBigDecimal().intValueExact() <= 0)
                    throw new InvalidResponseException("Bot API error code is invalid");
                JsonElement description = envelope.get("description");
                if (secret != null && !secret.isEmpty() && description != null
                        && description.isJsonPrimitive() && description.getAsJsonPrimitive().isString())
                    envelope.addProperty("description", description.getAsString().replace(secret, "[redacted]"));
            }
            checkDepth(envelope, MAX_JSON_DEPTH);
            Type responseType = TypeToken.getParameterized(ApiResponse.class, type).getType();
            return gson.fromJson(envelope, responseType);
        } catch (InvalidResponseException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new InvalidResponseException("Invalid Bot API response");
        }
    }

    private static JsonElement parseJson(String json) {
        if (json == null) throw new InvalidResponseException("Missing Bot API response");
        try (JsonReader reader = new JsonReader(new StringReader(json))) {
            JsonElement element = gson.getAdapter(JsonElement.class).read(reader);
            if (reader.peek() != JsonToken.END_DOCUMENT)
                throw new InvalidResponseException("Unexpected content after Bot API response");
            return element;
        } catch (IOException | IllegalStateException e) {
            throw new InvalidResponseException("Invalid Bot API JSON");
        }
    }

    private static void checkDepth(JsonElement element, int remaining) {
        if (!element.isJsonArray() && !element.isJsonObject()) return;
        if (remaining == 0) throw new InvalidResponseException("Bot API JSON is nested too deeply");
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) checkDepth(child, remaining - 1);
        } else {
            for (JsonElement child : element.getAsJsonObject().asMap().values()) checkDepth(child, remaining - 1);
        }
    }

    private static JsonArray normalizeUpdates(JsonArray source) {
        JsonArray updates = new JsonArray();
        for (JsonElement element : source) {
            int id;
            try {
                JsonElement value = element.getAsJsonObject().get("update_id");
                if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber())
                    throw new IllegalArgumentException();
                id = value.getAsBigDecimal().intValueExact();
                if (id <= 0 || id == Integer.MAX_VALUE) throw new IllegalArgumentException();
            } catch (RuntimeException e) {
                BotLog.error("Ignoring Bot API update without a valid update_id");
                continue;
            }

            try {
                checkDepth(element, MAX_JSON_DEPTH - 2);
                gson.fromJson(element, Update.class);
                updates.add(element);
            } catch (RuntimeException e) {
                BotLog.error("Ignoring malformed Bot API update {0}", id);
                JsonObject placeholder = new JsonObject();
                placeholder.addProperty("update_id", id);
                updates.add(placeholder);
            }
        }
        if (!source.isEmpty() && updates.isEmpty())
            throw new InvalidResponseException("Bot API batch contains no usable update IDs");
        return updates;
    }

    public static List<Update> parseUpdates(String json) {
        try {
            return gson.fromJson(normalizeUpdates(parseJson(json).getAsJsonArray()), UPDATES_TYPE);
        } catch (InvalidResponseException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new InvalidResponseException("Invalid Bot API update batch");
        }
    }
}
