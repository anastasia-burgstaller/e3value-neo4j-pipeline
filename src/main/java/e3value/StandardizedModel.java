package e3value;

import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

class StandardizedModel {

  private final Map<String, String> metadata;
  private final Map<String, List<String>> elements;
  private final Map<String, JsonNode> relations;

  StandardizedModel(Map<String, String> metadata, Map<String, List<String>> elements, Map<String, JsonNode> relations) {
    this.metadata = metadata;
    this.elements = elements;
    this.relations = relations;
  }

  Map<String, String> getMetadata() {
    return metadata;
  }

  Map<String, List<String>> getElements() {
    return elements;
  }

  Map<String, JsonNode> getRelations() {
    return relations;
  }
}
