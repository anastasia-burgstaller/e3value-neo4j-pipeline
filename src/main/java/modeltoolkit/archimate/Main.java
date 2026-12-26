package modeltoolkit.archimate;

import modeltoolkit.archimate.converter.ArchiMateTransformer;
import modeltoolkit.archimate.io.ArchiMateXmlReader;
import modeltoolkit.io.JsonWriter;
import modeltoolkit.neo4j.GraphMapper;
import modeltoolkit.neo4j.Neo4jRepository;
import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.GraphDatabase;

import java.nio.file.Path;

public class Main {

  public static void main(String[] args) throws Exception {

    Path inputPath = Path.of(
        "src/main/resources/examples/archimate/onlinehandel-archimate.xml"
    );

    var input = ArchiMateXmlReader.unmarshal(inputPath.toFile());

    ArchiMateTransformer transformer = new ArchiMateTransformer();

    var standardizedModel = transformer.transform(input);

    JsonWriter writer = new JsonWriter();

    writer.write(standardizedModel, Path.of("target/onlinehandel-archimate-standardized.json"));

    System.out.println("Transformation completed!");

    GraphMapper graphMapper = new GraphMapper(standardizedModel);
    var graphModel = graphMapper.map();

    System.out.println("Graph nodes: " + graphModel.nodes().size());
    System.out.println("Graph edges: " + graphModel.edges().size());

    String modelKey = inputPath.toRealPath().toUri().toString();

    String dbUri = "bolt://localhost:7687";
    String dbUser = "neo4j";
    String dbPassword = "Passwort1234";

    if (dbPassword == null || dbPassword.isBlank()) {
      throw new IllegalStateException(
          "NEO4J_DB_PASSWORD is not set."
      );
    }

    try (var driver = GraphDatabase.driver(
        dbUri, AuthTokens.basic(dbUser, dbPassword))) {

      driver.verifyConnectivity();

      System.out.println("Connection established.");

      Neo4jRepository repository = new Neo4jRepository(driver);

      repository.saveGraph(graphModel, modelKey);

      System.out.println("Graph successfully imported!");
    }
  }
}