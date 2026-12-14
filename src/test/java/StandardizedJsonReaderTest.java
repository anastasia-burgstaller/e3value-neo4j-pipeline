import modeltoolkit.io.StandardizedJsonReader;
import modeltoolkit.standardized.Individual;
import modeltoolkit.standardized.Participant;
import modeltoolkit.standardized.Relation;
import modeltoolkit.standardized.StandardizedJsonModel;
import org.junit.jupiter.api.Test;


import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;


public class StandardizedJsonReaderTest {

  @Test
  void shouldReadStandardizedJsonModel() throws IOException {
    StandardizedJsonReader reader = new StandardizedJsonReader();

    StandardizedJsonModel result = reader.read(Path.of("src/test/resources/standardized.json"));

    assertEquals("modeltoolkit/e3value", result.language());
    assertNull(result.languageVersion());
    assertNull(result.metaModelVersion());

    assertEquals("0", result.modelData().id());
    assertEquals("and", result.modelData().name());

    assertEquals(13, result.modelData().individualTypes().size());
    assertEquals(13, result.modelData().relationTypes().size());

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
  }

  @Test
  void shouldReadIndividualProperties() throws IOException {
    StandardizedJsonReader reader = new StandardizedJsonReader();

    StandardizedJsonModel result = reader.read(Path.of("src/test/resources/standardized.json"));
    Individual individual= result.modelData().individualTypes()
        .stream()
        .filter(type -> type.type().equals("Formula"))
        .flatMap(type -> type.individuals().stream())
        .filter(i -> i.id().equals("46"))
        .findFirst()
        .orElseThrow();

    assertEquals("EXPENSES", individual.name());
    assertEquals("0", individual.properties().get("value"));
    assertEquals(0, individual.properties().get("type"));
  }

  @Test
  void shouldReadRelationParticipants() throws IOException {
    StandardizedJsonReader reader = new StandardizedJsonReader();

    StandardizedJsonModel result = reader.read(Path.of("src/test/resources/standardized.json"));
    Relation relation = result.modelData().relationTypes()
        .stream()
        .filter(type -> type.type().equals("assignedToContainer"))
        .flatMap(type -> type.relations().stream())
        .filter(r -> r.id().equals("assignedToContainer:5:2"))
        .findFirst()
        .orElseThrow();

    assertEquals(2, relation.participants().size());

    assertTrue(relation.participants().contains(new Participant("source", "5")));
  }
}
