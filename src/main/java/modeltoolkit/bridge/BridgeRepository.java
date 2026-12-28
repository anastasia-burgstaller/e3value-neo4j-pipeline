package modeltoolkit.bridge;

import org.neo4j.driver.Driver;
import org.neo4j.driver.Session;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Map;

public class BridgeRepository {

  private final Driver driver;

  public BridgeRepository(Driver driver) {
    this.driver = driver;
  }

  public MatchingResult createBridgeModel(
      String sourceModelKey,
      String targetModelKey
  ) throws IOException {

    Map<String, Object> parameters = Map.of(
        "sourceModelKey", sourceModelKey,
        "targetModelKey", targetModelKey
    );

    String createBridge = readCypher("create-bridge.cypher");
    String clearMatches = readCypher("clear-matches.cypher");
    String matchIndividuals = readCypher("match-individuals.cypher");
    String matchValueTransfers = readCypher("match-value-transfers.cypher");
    String matchRelations = readCypher("match-relations.cypher");

    try (Session session = driver.session()) {

      return session.executeWrite(tx -> {

        var result = tx.run(createBridge, parameters);

        if (!result.hasNext()) {
          throw new IllegalArgumentException(
              "One or both models were not found."
          );
        }

        result.single();

        // Remove matches from previous matching runs
        tx.run(clearMatches, parameters).consume();

        long individualMatches = tx.run(matchIndividuals, parameters)
            .single()
            .get("matches")
            .asLong();

        long valueTransferMatches = tx.run(matchValueTransfers, parameters)
            .single()
            .get("matches")
            .asLong();

        long relationMatches = tx.run(matchRelations, parameters)
            .single()
            .get("matches")
            .asLong();

        return new MatchingResult(
            individualMatches,
            valueTransferMatches,
            relationMatches
        );
      });
    }
  }

  private String readCypher(String fileName) throws IOException {

    String resourcePath = "/cypher/bridge/" + fileName;

    try (InputStream input =
             BridgeRepository.class.getResourceAsStream(resourcePath)) {

      if (input == null) {
        throw new IOException(
            "Cypher resource not found: " + resourcePath
        );
      }

      return new String(
          input.readAllBytes(),
          StandardCharsets.UTF_8
      );
    }
  }

  public void exportCsv(String sourceModelKey, String targetModelKey, Path outputPath) throws IOException {
    Map<String, Object> parameters = Map.of(
        "sourceModelKey", sourceModelKey,
        "targetModelKey", targetModelKey
    );

    String query = readCypher("export-matches.cypher");

    String[] columns = {
        "classification",
        "ruleId",
        "sourceModelKey",
        "sourceId",
        "sourceType",
        "sourceName",
        "sourceKind",
        "targetModelKey",
        "targetId",
        "targetType",
        "targetName",
        "targetKind",
        "reason",
        "status"
    };

    var lines = new ArrayList<String>();

    lines.add(String.join(";", columns));

    try (Session session = driver.session()) {

      var records = session.executeRead(tx ->
          tx.run(query, parameters).list()
      );

      for (var record : records) {

        var values = new ArrayList<String>();

        for (String column : columns) {
          String value = record.get(column).asString("");
          values.add(escapeCsv(value));
        }

        lines.add(String.join(";", values));
      }
    }

    Files.createDirectories(outputPath.toAbsolutePath().getParent());

    Files.write(outputPath, lines, StandardCharsets.UTF_8);
  }

  private String escapeCsv(String value) {
    return "\"" + value.replace("\"", "\"\"") + "\"";
  }

  public record MatchingResult(
      long individualMatches,
      long valueTransferMatches,
      long relationMatches
  ) {

    public long totalMatches() {
      return individualMatches
          + valueTransferMatches
          + relationMatches;
    }
  }
}