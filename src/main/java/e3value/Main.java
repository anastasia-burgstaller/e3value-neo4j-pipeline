package e3value;

import e3value.converter.E3ValueTransformer;
import e3value.io.JsonModelReader;
import e3value.io.JsonWriter;
import e3value.neo4j.GraphMapper;
import e3value.neo4j.Neo4jRepository;
import e3value.neo4j.graph.GraphModel;
import e3value.standardized.StandardizedJsonModel;
import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.GraphDatabase;
import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.nio.file.Path;

import java.nio.file.Files;

public class Main {

  public static void main(String[] args) throws IOException {

    JsonModelReader reader = new JsonModelReader();
    JsonWriter writer = new JsonWriter();
    E3ValueTransformer transformer = new E3ValueTransformer();

    //Read original model
    JsonNode input = reader.read(Path.of("src/main/resources/examples/incoming-example.json"));

    //Transform to standardized model
    StandardizedJsonModel standardizedJsonModel = transformer.transform(input);

    //Write standardized JSON
    Files.createDirectories(Path.of("target"));

    writer.write(
        standardizedJsonModel,
        Path.of("target/standardized.json")
    );

    System.out.println("Transformation completed!");

    //Map standardized model to graph model
    GraphMapper mapper = new GraphMapper(standardizedJsonModel);
    GraphModel graphModel = mapper.map();

    System.out.println("Graph mapping completed");
    System.out.println("Nodes: " + graphModel.nodes().size());
    System.out.println("Edges: " + graphModel.edges().size());

    //Connect to Neo4j
    final String dbUri = "bolt://localhost:7687";
    final String dbUser = "neo4j";
    final String dbPassword = System.getenv("NEO4J_DB_PASSWORD");

    try (var driver = GraphDatabase.driver(dbUri, AuthTokens.basic(dbUser, dbPassword))) {
      driver.verifyConnectivity();
      System.out.println("Connection established.");

      //Store graph in Neo4j
      Neo4jRepository neo4jRepository = new Neo4jRepository(driver);
      neo4jRepository.saveGraph(graphModel);

      System.out.println("Graph created.");
    }
  }
}