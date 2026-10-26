package e3value;

import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.GraphDatabase;

import java.io.IOException;

public class Main {

  public static void main(String[] args) throws IOException {

    final String dbUri = "bolt://localhost:7687";
    final String dbUser = "neo4j";
    final String dbPassword = System.getenv("NEO4J_DB_PASSWORD");

    try (var driver = GraphDatabase.driver(dbUri, AuthTokens.basic(dbUser, dbPassword))) {
      driver.verifyConnectivity();
      System.out.println("Connection established.");
      JsonReader jsonReader = new JsonReader();
      GraphMapper graphMapper = new GraphMapper(jsonReader.read());
      Neo4jRepository neo4jRepository = new Neo4jRepository(driver);
      neo4jRepository.saveGraph(graphMapper.map());
    }
  }
}