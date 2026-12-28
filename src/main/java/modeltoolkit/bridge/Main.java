package modeltoolkit.bridge;

import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.GraphDatabase;

import java.nio.file.Path;

public class Main {

  public static void main(String[] args) throws Exception {

    if (args.length != 2) {
      throw new IllegalArgumentException(
          "Expected paths to an e3value and an ArchiMate model."
      );
    }

    Path e3valuePath = Path.of(args[0]);
    Path archimatePath = Path.of(args[1]);

    String sourceModelKey =
        e3valuePath.toRealPath().toUri().toString();

    String targetModelKey =
        archimatePath.toRealPath().toUri().toString();

    String dbUri = "bolt://localhost:7687";
    String dbUser = "neo4j";
    String dbPassword = System.getenv("NEO4J_DB_PASSWORD");

    if (dbPassword == null || dbPassword.isBlank()) {
      throw new IllegalStateException(
          "NEO4J_DB_PASSWORD is not set."
      );
    }

    try (var driver = GraphDatabase.driver(
        dbUri, AuthTokens.basic(dbUser, dbPassword))) {

      driver.verifyConnectivity();

      BridgeRepository repository =
          new BridgeRepository(driver);

      var result = repository.createBridgeModel(
          sourceModelKey,
          targetModelKey
      );

      System.out.println("Bridge model created.");
      System.out.println("Individual matches: "
          + result.individualMatches());
      System.out.println("Value transfer matches: "
          + result.valueTransferMatches());
      System.out.println("Relation matches: "
          + result.relationMatches());
      System.out.println("Total matches: "
          + result.totalMatches());

      Path reportPath = Path.of("target", "bridge-report.csv");

      repository.exportCsv(
          sourceModelKey,
          targetModelKey,
          reportPath
      );

      System.out.println("CSV report created: "
          + reportPath.toAbsolutePath());
    }
  }
}