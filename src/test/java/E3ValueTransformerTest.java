import modeltoolkit.e3value.converter.E3ValueTransformer;
import modeltoolkit.e3value.io.JsonModelReader;
import modeltoolkit.standardized.Individual;
import modeltoolkit.standardized.Participant;
import modeltoolkit.standardized.Relation;
import modeltoolkit.standardized.RelationType;
import modeltoolkit.standardized.StandardizedJsonModel;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;


class E3ValueTransformerTest {

  @Test
  void shouldTransformExampleModel() throws IOException {
    JsonModelReader reader = new JsonModelReader();
    E3ValueTransformer e3ValueTransformer = new E3ValueTransformer();

    JsonNode input = reader.read(Path.of("src/main/resources/examples/incoming-example.json"));

    StandardizedJsonModel result = e3ValueTransformer.transform(input);

    int individualCount = result.modelData().individualTypes()
        .stream()
        .mapToInt(type -> type.individuals().size())
        .sum();

    int relationCount = result.modelData().relationTypes()
        .stream()
        .mapToInt(type -> type.relations().size())
        .sum();

    assertEquals(80, individualCount);
    assertEquals(93, relationCount);
    assertEquals("modeltoolkit/e3value", result.language());
    assertEquals("0", result.modelData().id());
    assertEquals("and", result.modelData().name());
  }

  @Test
  void shouldOnlyReferenceExistingIndividuals() throws IOException {
    JsonModelReader reader = new JsonModelReader();
    E3ValueTransformer e3ValueTransformer = new E3ValueTransformer();

    JsonNode input = reader.read(Path.of("src/main/resources/examples/incoming-example.json"));

    StandardizedJsonModel result = e3ValueTransformer.transform(input);

    //collect all individual-IDS
    Set<String> individualIds = result.modelData().individualTypes()
        .stream()
        .flatMap(type -> type.individuals().stream())
        .map(Individual::id)
        .collect(Collectors.toSet());

    //check all relation references
    for(RelationType relationType : result.modelData().relationTypes()) {
      for(Relation relation : relationType.relations()) {
        for(Participant participant : relation.participants()) {
          assertTrue(
              individualIds.contains(participant.id()),
              "Unknown individual ID " + participant.id());
        }
      }
    }
  }
}
