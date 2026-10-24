package e3value;

import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

public record StandardizedModel(Map<String, String> metadata,
                         Map<String, List<String>> elements,
                         Map<String, JsonNode> relations
) {}
