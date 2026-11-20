package e3value.neo4j.model;

import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

public record IntermediateModel(Map<String, String> metadata,
                                Map<String, List<String>> elements,
                                Map<String, JsonNode> relations
) {}
