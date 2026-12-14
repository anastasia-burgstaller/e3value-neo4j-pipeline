package modeltoolkit.io;

import modeltoolkit.standardized.StandardizedJsonModel;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Path;

public class StandardizedJsonReader {

  private final ObjectMapper mapper = new ObjectMapper();

  public StandardizedJsonModel read(Path path) throws IOException {
    return mapper.readValue(path.toFile(), StandardizedJsonModel.class);
  }
}
