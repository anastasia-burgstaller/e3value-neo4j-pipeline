package e3value.neo4j;

import e3value.neo4j.graph.GraphEdge;
import e3value.neo4j.graph.GraphModel;
import e3value.neo4j.graph.GraphNode;
import e3value.neo4j.model.IntermediateModel;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class GraphMapper {

  private final IntermediateModel intermediateModel;

  public GraphMapper(IntermediateModel intermediateModel) {
    this.intermediateModel = intermediateModel;
  }

  public GraphModel map() {
    List<GraphNode> nodes = new ArrayList<>();
    List<GraphEdge> edges = new ArrayList<>();

    mapNodes(nodes);
    mapRelations(nodes, edges);

    return new GraphModel("12345", "TestModel", intermediateModel.metadata(), nodes, edges);
  }

  private void mapNodes(List<GraphNode> nodes) {
    Map<String, List<String>> elements = intermediateModel.elements();
    for (Map.Entry<String, List<String>> entry : elements.entrySet()) {
      for (String value : entry.getValue()) {
        nodes.add(new GraphNode(value, value, entry.getKey()));
      }
    }
  }

  private void mapRelations(List<GraphNode> nodes, List<GraphEdge> edges) {
    Map<String, JsonNode> relations = intermediateModel.relations();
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
