package com.embl.parser;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.MissingNode;

import java.util.ArrayList;
import java.util.List;

final class JsonNodes {

    private JsonNodes() {
    }

    static JsonNode child(JsonNode node, String... fields) {
        if (node == null || fields == null || !node.isObject()) {
            return MissingNode.getInstance();
        }
        for (String field : fields) {
            JsonNode child = node.get(field);
            if (child != null && !child.isNull() && !child.isMissingNode()) {
                return child;
            }
        }
        return MissingNode.getInstance();
    }

    static String text(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode() || node.isContainer()) {
            return null;
        }
        String value = node.asText();
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    static String text(JsonNode node, String... fields) {
        return text(child(node, fields));
    }

    static Long longValue(JsonNode node, String... fields) {
        JsonNode value = child(node, fields);
        if (value.isNumber()) {
            return value.longValue();
        }
        String text = text(value);
        if (text == null) {
            return null;
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    static Double doubleValue(JsonNode node, String... fields) {
        JsonNode value = child(node, fields);
        if (value.isNumber()) {
            return value.doubleValue();
        }
        String text = text(value);
        if (text == null) {
            return null;
        }
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    static List<JsonNode> elements(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return List.of();
        }
        if (node.isArray()) {
            List<JsonNode> values = new ArrayList<>(node.size());
            for (JsonNode item : node) {
                if (item != null && !item.isNull() && !item.isMissingNode()) {
                    values.add(item);
                }
            }
            return values;
        }
        return List.of(node);
    }

    static List<JsonNode> elements(JsonNode node, String... fields) {
        return elements(child(node, fields));
    }

    static List<String> texts(JsonNode node, String... fields) {
        List<String> values = new ArrayList<>();
        for (JsonNode item : elements(node, fields)) {
            String text = text(item);
            if (text != null) {
                values.add(text);
            }
        }
        return values;
    }
}
