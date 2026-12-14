package modeltoolkit.e3value.io;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Path;

public class JsonModelReader {

  private final ObjectMapper mapper = new ObjectMapper();

  public JsonNode read(Path path) throws IOException {
    return mapper.readTree(path.toFile());
  }
}
