package e3value.io;

import e3value.model.MetaModel;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Path;

public class JsonWriter {

  private final ObjectMapper mapper = new ObjectMapper();

  public void write(MetaModel model, Path path) {
    mapper.writerWithDefaultPrettyPrinter().writeValue(path.toFile(), model);
  }
}
