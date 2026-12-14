package modeltoolkit.neo4j;

import modeltoolkit.neo4j.graph.GraphEdge;
import modeltoolkit.neo4j.graph.GraphModel;
import modeltoolkit.neo4j.graph.GraphNode;
import modeltoolkit.standardized.Individual;
import modeltoolkit.standardized.IndividualType;
import modeltoolkit.standardized.Participant;
import modeltoolkit.standardized.Relation;
import modeltoolkit.standardized.RelationType;
import modeltoolkit.standardized.StandardizedJsonModel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static modeltoolkit.neo4j.graph.GraphNodeKind.INDIVIDUAL;
import static modeltoolkit.neo4j.graph.GraphNodeKind.RELATION;

public class GraphMapper {

  private final StandardizedJsonModel standardizedJsonModel;

  public GraphMapper(StandardizedJsonModel standardizedJsonModel) {
    this.standardizedJsonModel = standardizedJsonModel;
  }

  public GraphModel map() {
    List<GraphNode> nodes = new ArrayList<>();
    List<GraphEdge> edges = new ArrayList<>();

    mapNodes(nodes);
    mapRelations(nodes, edges);

    return new GraphModel(
        standardizedJsonModel.modelData().id(),
        standardizedJsonModel.modelData().name(),
        mapMetadata(),
        nodes,
        edges,
        standardizedJsonModel.modelData().properties(),
        standardizedJsonModel.modelData().propertyDefinitions());
  }

  private Map<String, String> mapMetadata() {
    Map<String, String> metadata = new LinkedHashMap<>();
    metadata.put("language", standardizedJsonModel.language());
    metadata.put("languageVersion", standardizedJsonModel.languageVersion());
    metadata.put("metaModelVersion", standardizedJsonModel.metaModelVersion());
    return metadata;
  }

  private void mapNodes(List<GraphNode> nodes) {
    for(IndividualType individualType : standardizedJsonModel.modelData().individualTypes()) {
      for(Individual individual : individualType.individuals()) {
        nodes.add(new GraphNode(
            individual.id(),
            individual.name(),
            individualType.type(),
            individualType.originalType(),
            INDIVIDUAL,
            individual.properties()));
      }
    }
  }

  private void mapRelations(List<GraphNode> nodes, List<GraphEdge> edges) {
    for(RelationType relationType : standardizedJsonModel.modelData().relationTypes()) {
      for(Relation relation : relationType.relations()) {
        nodes.add(new GraphNode(
            relation.id(),
            null,
            relationType.type(),
            null,
            RELATION,
            relation.properties()
        ));

        for(Participant participant : relation.participants()) {
          String edgeId = relation.id() + ":" + participant.role() + ":" + participant.id();
          edges.add(new GraphEdge(
              edgeId,
              participant.role(),
              relation.id(),
              participant.id()
          ));
        }
      }
    }
  }
}
