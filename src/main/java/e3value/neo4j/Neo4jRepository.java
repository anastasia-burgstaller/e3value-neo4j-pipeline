package e3value.neo4j;

import e3value.neo4j.cypher.CypherStatement;
import e3value.neo4j.graph.GraphEdge;
import e3value.neo4j.graph.GraphModel;
import e3value.neo4j.graph.GraphNode;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Session;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Neo4jRepository {

  private final Driver driver;

  public Neo4jRepository(Driver driver) {
    this.driver = driver;
  }

  public void saveGraph(GraphModel graphModel) {
    try(Session session = driver.session()) {
      List<CypherStatement> cypherStatements = new ArrayList<>();
      saveModel(graphModel, cypherStatements);
      saveNodes(graphModel, cypherStatements);
      saveEdges(graphModel, cypherStatements);
      session.executeWriteWithoutResult(tx -> {
        for (CypherStatement statement : cypherStatements) {
          tx.run(statement.cypher(), statement.parameters());
        }
      });
    }
  }

  private void saveModel(GraphModel graphModel, List<CypherStatement> cypherStatements) {
    String cypher = """
                MERGE (m:Model {id: $id, language: $language})
                SET m.name = $name
                SET m += $metadata
                """;
    Map<String, Object> params = new HashMap<>();
    params.put("id", graphModel.id());
    params.put("name", graphModel.name());
    params.put("language", graphModel.metadata().get("language"));
    params.put("metadata", graphModel.metadata());
    cypherStatements.add(new CypherStatement(cypher, params));
  }

  private void saveNodes(GraphModel graphModel, List<CypherStatement> cypherStatements) {
    for (GraphNode node : graphModel.nodes()) {

      if("Model".equals(node.type())) {
        throw new IllegalArgumentException("Reserved node label: Model");
      }

      for(String key : node.properties().keySet()) {

        if(key.equals("id")
            || key.equals("modelId")
            || key.equals("name")
            || key.equals("modelLanguage")
            || key.equals("originalType")
            || key.equals("nodeKind")
            || key.equals("displayName")) {
          throw new IllegalArgumentException("Reserved property name" + key);
        }
      }
      String cypher = """
                MATCH (m:Model {id: $modelId, language: $modelLanguage})
                MERGE (n:GraphNode {id: $id, modelId: $modelId, modelLanguage: $modelLanguage, nodeKind: $nodeKind})
                SET n:$($type)
                SET n.name = $name
                SET n += $properties
                SET n.originalType = $originalType
                SET n.displayName = $displayName
                MERGE (n)-[:PART_OF]->(m)
                """;
      Map<String, Object> params = new HashMap<>();
      params.put("type", node.type());
      params.put("id", node.id());
      params.put("name", node.name());
      params.put("modelId", graphModel.id());
      params.put("modelLanguage", graphModel.metadata().get("language"));
      params.put("originalType", node.originalType());
      params.put("nodeKind", node.kind().name());
      params.put("properties", prefixProperties(node.properties()));
      params.put("displayName", createDisplayName(node));
      cypherStatements.add(new CypherStatement(cypher, params));
    }
  }

  private void saveEdges(GraphModel graphModel, List<CypherStatement> cypherStatements) {
    for (GraphEdge edge : graphModel.edges()) {
      String cypher = """
                MATCH (s: GraphNode {
                id: $sourceId, 
                modelId: $modelId, 
                modelLanguage: $modelLanguage, 
                nodeKind: "RELATION"})
                MATCH (t: GraphNode {
                id: $targetId, 
                modelId: $modelId, 
                modelLanguage: $modelLanguage,
                nodeKind: "INDIVIDUAL"})
                MERGE (s)-[r:$($name) {id: $id}]->(t)
                """;
      Map<String, Object> params = new HashMap<>();
      params.put("sourceId", edge.sourceId());
      params.put("targetId", edge.targetId());
      params.put("name", edge.name());
      params.put("id", edge.id());
      params.put("modelId", graphModel.id());
      params.put("modelLanguage", graphModel.metadata().get("language"));
      cypherStatements.add(new CypherStatement(cypher, params));
    }
  }

  private String createDisplayName(GraphNode node) {
    if(node.name() != null && !node.name().isBlank()) {
      return node.name();
    }

    if(node.id().startsWith(node.type() + ":")) {
      return node.id();
    }
    return node.type() + ":" + node.id();
  }

  private Map<String, Object> prefixProperties(Map<String, Object> properties) {
    Map<String, Object> prefixedProperties = new HashMap<>();

    for(Map.Entry<String, Object> entry : properties.entrySet()) {
      prefixedProperties.put("prop__" + entry.getKey(), entry.getValue());
    }

    return prefixedProperties;
  }
}