package e3value.io;

import e3value.standardized.StandardizedJsonModel;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;

public class JsonWriter {

  private final ObjectMapper mapper = new ObjectMapper();

  public void write(StandardizedJsonModel model, Path path) {
    mapper.writerWithDefaultPrettyPrinter().writeValue(path.toFile(), model);
  }
}
