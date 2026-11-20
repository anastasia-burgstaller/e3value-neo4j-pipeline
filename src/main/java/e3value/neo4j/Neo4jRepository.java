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
      saveEdges(graphModel.edges(), cypherStatements);
      session.executeWriteWithoutResult(tx -> {
        for (CypherStatement statement : cypherStatements) {
          tx.run(statement.cypher(), statement.parameters());
        }
      });
    }
  }

  private void saveModel(GraphModel graphModel, List<CypherStatement> cypherStatements) {
    String cypher = """
                MERGE (m:Model {id: $id})
                SET m.name = $name
                SET m += $metadata
                """;
    Map<String, Object> params = new HashMap<>();
    params.put("id", graphModel.id());
    params.put("name", graphModel.name());
    params.put("metadata", graphModel.metadata());
    cypherStatements.add(new CypherStatement(cypher, params));
  }

  private void saveNodes(GraphModel graphModel, List<CypherStatement> cypherStatements) {
    for (GraphNode node : graphModel.nodes()) {
      String cypher = """
                MERGE (n:$($type) {id: $id})
                SET n.name = $name
                MATCH (m:Model {id: $modelId})
                MERGE (n)-[:PART_OF]->(m)
                """;
      Map<String, Object> params = new HashMap<>();
      params.put("type", node.type());
      params.put("id", node.id());
      params.put("name", node.name());
      params.put("modelId", graphModel.id());
      cypherStatements.add(new CypherStatement(cypher, params));
    }
  }

  private void saveEdges(List<GraphEdge> edges, List<CypherStatement> cypherStatements) {
    for (GraphEdge edge: edges) {
      String cypher = """
                MATCH (s {id: $sourceId})
                MATCH (t {id: $targetId})
                MERGE (s)-[r:$($name) {id: $id}]->(t)
                """;
      Map<String, Object> params = new HashMap<>();
      params.put("sourceId", edge.sourceId());
      params.put("targetId", edge.targetId());
      params.put("name", edge.name());
      params.put("id", edge.id());
      cypherStatements.add(new CypherStatement(cypher, params));
    }
  }
}