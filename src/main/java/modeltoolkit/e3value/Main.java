
package modeltoolkit.e3value;

import modeltoolkit.e3value.converter.E3ValueTransformer;
import modeltoolkit.e3value.io.JsonModelReader;
import modeltoolkit.io.JsonWriter;
import modeltoolkit.neo4j.GraphMapper;
import modeltoolkit.neo4j.Neo4jRepository;
import modeltoolkit.neo4j.graph.GraphModel;
import modeltoolkit.standardized.StandardizedJsonModel;
import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.GraphDatabase;
import tools.jackson.databind.JsonNode;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.io.Console;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.Callable;

@Command(
    name = "e3value-neo4j-pipeline",
    mixinStandardHelpOptions = true,
    version = "1.0-SNAPSHOT",
    description = "Transforms e3value models into standardized JSON "
        + "and imports them into Neo4j."
)
public class Main implements Callable<Integer> {

  @Parameters(
      index = "0",
      paramLabel = "FILE",
      description = "Path to the original e3value JSON file."
  )
  private Path inputPath;

  @Option(
      names = {"-o", "--output"},
      description = "Output path for the standardized JSON file."
  )
  private Path outputPath;

  @Option(
      names = {"-u", "--uri"},
      description = "Neo4j connection URI.",
      defaultValue = "bolt://localhost:7687"
  )
  private String dbUri;

  @Option(
      names = {"-U", "--user"},
      description = "Neo4j username.",
      defaultValue = "neo4j"
  )
  private String dbUser;

  public static void main(String[] args) {
    int exitCode = new CommandLine(new Main()).execute(args);
    System.exit(exitCode);
  }

  @Override
  public Integer call() throws IOException {

    // Validate input file
    if(!Files.isRegularFile(inputPath)
        || !Files.isReadable(inputPath)) {

      System.err.println(
          "Invalid or unreadable input file: " + inputPath
      );
      return 1;
    }

    // Generate output path if not provided
    if (outputPath == null) {
      outputPath = createOutputPath(inputPath);
    }

    // Prevent overwriting the original model
    if(inputPath.toAbsolutePath().normalize()
        .equals(outputPath.toAbsolutePath().normalize())
        || (Files.exists(outputPath)
        && Files.isSameFile(inputPath, outputPath))) {

      System.err.println(
          "Input and output files must be different."
      );
      return 1;
    }

    // Read database password
    String dbPassword = readDbPassword();

    if(dbPassword == null || dbPassword.isBlank()) {
      System.err.println(
          "No Neo4j password provided. "
              + "Please set NEO4J_DB_PASSWORD "
              + "or use an interactive terminal."
      );
      return 1;
    }

    JsonModelReader reader = new JsonModelReader();
    JsonWriter writer = new JsonWriter();
    E3ValueTransformer transformer = new E3ValueTransformer();

    //Read original model
    JsonNode input = reader.read(inputPath);

    //Transform to standardized model
    StandardizedJsonModel standardizedJsonModel =
        transformer.transform(input);

    //Write standardized JSON
    Files.createDirectories(
        outputPath.toAbsolutePath().getParent()
    );

    writer.write(standardizedJsonModel, outputPath);

    System.out.println("Transformation completed!");
    System.out.println(
        "Output file: " + outputPath.toAbsolutePath()
    );

    //Map standardized model to graph model
    GraphMapper mapper = new GraphMapper(standardizedJsonModel);
    GraphModel graphModel = mapper.map();

    System.out.println("Graph mapping completed");
    System.out.println("Nodes: " + graphModel.nodes().size());
    System.out.println("Edges: " + graphModel.edges().size());

    //Connect to Neo4j
    try (var driver = GraphDatabase.driver(
        dbUri, AuthTokens.basic(dbUser, dbPassword))) {

      driver.verifyConnectivity();
      System.out.println("Connection established.");

      //Store graph in Neo4j
      Neo4jRepository neo4jRepository =
          new Neo4jRepository(driver);

      String modelKey = inputPath.toRealPath().toUri().toString();

      neo4jRepository.saveGraph(graphModel, modelKey);

      System.out.println("Graph created.");
    }

    return 0;
  }

  private static Path createOutputPath(Path inputPath) {
    String fileName = inputPath.getFileName().toString();

    int extensionIndex = fileName.lastIndexOf('.');

    String baseName = extensionIndex > 0
        ? fileName.substring(0, extensionIndex)
        : fileName;

    return Path.of("target", baseName + "-standardized.json");
  }

  private static String readDbPassword() {
    String password = System.getenv("NEO4J_DB_PASSWORD");

    if(password != null && !password.isBlank()) {
      return password;
    }

    Console console = System.console();

    if(console == null) {
      return null;
    }

    char[] input = console.readPassword("Enter Neo4j password: ");

    if(input == null || input.length == 0) {
      return null;
    }

    try {
      return new String(input);
    } finally {
      Arrays.fill(input, '\0');
    }
  }
}
