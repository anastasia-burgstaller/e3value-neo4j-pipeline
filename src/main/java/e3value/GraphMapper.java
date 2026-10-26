package e3value;

import e3value.graph.GraphEdge;
import e3value.graph.GraphModel;
import e3value.graph.GraphNode;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class GraphMapper {

  private final StandardizedModel standardizedModel;

  GraphMapper(StandardizedModel standardizedModel) {
    this.standardizedModel = standardizedModel;
  }

  GraphModel map() {
    List<GraphNode> nodes = new ArrayList<>();
    List<GraphEdge> edges = new ArrayList<>();

    mapNodes(nodes);
    mapRelations(nodes, edges);

    return new GraphModel("12345", "TestModel", standardizedModel.metadata(), nodes, edges);
  }

  private void mapNodes(List<GraphNode> nodes) {
    Map<String, List<String>> elements = standardizedModel.elements();
    for (Map.Entry<String, List<String>> entry : elements.entrySet()) {
      for (String value : entry.getValue()) {
        nodes.add(new GraphNode(value, value, entry.getKey()));
      }
    }
  }

  private void mapRelations(List<GraphNode> nodes, List<GraphEdge> edges) {
    Map<String, JsonNode> relations = standardizedModel.relations();
    for (Map.Entry<String, JsonNode> entry : relations.entrySet()) {
      for(JsonNode relationInstance : entry.getValue()) {
        String id = entry.getKey().toLowerCase() + "-" + nodes.size();
        nodes.add(new GraphNode(id, null, entry.getKey()));
        for(Map.Entry<String, JsonNode> involvement : relationInstance.properties()) {
          edges.add(new GraphEdge(id + "-" + involvement.getKey(), involvement.getKey(), id, involvement.getValue().asString()));
        }
      }
    }
  }
}
