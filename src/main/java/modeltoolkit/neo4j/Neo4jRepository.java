package modeltoolkit.neo4j;

import modeltoolkit.neo4j.cypher.CypherStatement;
import modeltoolkit.neo4j.graph.GraphEdge;
import modeltoolkit.neo4j.graph.GraphModel;
import modeltoolkit.neo4j.graph.GraphNode;
import modeltoolkit.standardized.PropertyDefinition;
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

  public void saveGraph(GraphModel graphModel, String modelKey) {
    try(Session session = driver.session()) {
      List<CypherStatement> cypherStatements = new ArrayList<>();
      saveModel(graphModel, modelKey, cypherStatements);
      savePropertyDefinitions(graphModel, modelKey, cypherStatements);
      saveNodes(graphModel, modelKey, cypherStatements);
      saveEdges(graphModel, modelKey, cypherStatements);
      session.executeWriteWithoutResult(tx -> {
        for (CypherStatement statement : cypherStatements) {
          tx.run(statement.cypher(), statement.parameters());
        }
      });
    }
  }

  private void saveModel(GraphModel graphModel, String modelKey, List<CypherStatement> cypherStatements) {
    String cypher = """
                MERGE (m:Model {modelKey: $modelKey, language: $language})
                SET m.id = $id
                SET m.name = $name
                SET m += $metadata
                SET m += $properties
                """;
    Map<String, Object> params = new HashMap<>();
    params.put("modelKey", modelKey);
    params.put("id", graphModel.id());
    params.put("name", graphModel.name());
    params.put("language", graphModel.metadata().get("language"));
    params.put("metadata", graphModel.metadata());
    params.put("properties", prefixProperties(graphModel.properties()));
    cypherStatements.add(new CypherStatement(cypher, params));
  }

  private void saveNodes(GraphModel graphModel, String modelKey, List<CypherStatement> cypherStatements) {
    for (GraphNode node : graphModel.nodes()) {

      if("Model".equals(node.type())) {
        throw new IllegalArgumentException("Reserved node label: Model");
      }

      String cypher = """
                MATCH (m:Model {modelKey: $modelKey, language: $modelLanguage})
                MERGE (n:GraphNode {id: $id, modelKey: $modelKey, modelId: $modelId, modelLanguage: $modelLanguage, nodeKind: $nodeKind})
                SET n:$($type)
                SET n.modelId = $modelId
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
      params.put("modelKey", modelKey);
      params.put("modelId", graphModel.id());
      params.put("modelLanguage", graphModel.metadata().get("language"));
      params.put("originalType", node.originalType());
      params.put("nodeKind", node.kind().name());
      params.put("properties", prefixProperties(node.properties()));
      params.put("displayName", createDisplayName(node));
      cypherStatements.add(new CypherStatement(cypher, params));
    }
  }

  private void saveEdges(GraphModel graphModel, String modelKey, List<CypherStatement> cypherStatements) {
    for (GraphEdge edge : graphModel.edges()) {
      String cypher = """
                MATCH (s: GraphNode {
                id: $sourceId, 
                modelKey: $modelKey, 
                modelLanguage: $modelLanguage, 
                nodeKind: "RELATION"})
                MATCH (t: GraphNode {
                id: $targetId, 
                modelKey: $modelKey, 
                modelLanguage: $modelLanguage,
                nodeKind: "INDIVIDUAL"})
                MERGE (s)-[r:$($name) {id: $id}]->(t)
                """;
      Map<String, Object> params = new HashMap<>();
      params.put("sourceId", edge.sourceId());
      params.put("targetId", edge.targetId());
      params.put("name", edge.name());
      params.put("id", edge.id());
      params.put("modelKey", modelKey);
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

  private void savePropertyDefinitions(GraphModel graphModel, String modelKey, List<CypherStatement> cypherStatements) {
    for(PropertyDefinition definition: graphModel.propertyDefinitions()) {
      String cypher = """
        MATCH (m:Model {
            modelKey: $modelKey,
            language: $language
        })
        MERGE (p:PropertyDefinition:Metadata {
            id: $id,
            modelKey: $modelKey,
            modelLanguage: $language
        })
        SET p.name = $name
        SET p.dataType = $dataType
        MERGE (m)-[:DEFINES_PROPERTY]->(p)
        """;

      Map<String, Object> params = new HashMap<>();

      params.put("id", definition.id());
      params.put("name", definition.name());
      params.put("dataType", definition.dataType());
      params.put("modelKey", modelKey);
      params.put("language", graphModel.metadata().get("language"));

      cypherStatements.add(new CypherStatement(cypher, params));
    }
  }
}