package e3value.neo4j;

import e3value.neo4j.model.IntermediateModel;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class JsonReader {

  private final ObjectMapper mapper = new ObjectMapper();

  public IntermediateModel read() throws IOException {

    String exampleJson = "src/main/resources/examples/standardized-example.json";

    try(InputStream is = new FileInputStream(exampleJson)) {
      JsonNode root = mapper.readTree(is);
      Map<String, String> metadata = new LinkedHashMap<>();
      for(Map.Entry<String, JsonNode> entries : root.properties()) {
        String key = entries.getKey();
        JsonNode values = entries.getValue();

        if(!key.equals("model")) {
          metadata.put(key, values.asString());
        }
      }

      JsonNode model = root.get("model");
      Map<String, List<String>> elements = new LinkedHashMap<>();
      Map<String, JsonNode> relations = new LinkedHashMap<>();

      for(Map.Entry<String, JsonNode> entries : model.properties()) {
        String key = entries.getKey();
        JsonNode values = entries.getValue();

        List<String> valuesList = new ArrayList<>();

        for(JsonNode value : values) {
          if(value.isString()) {
            valuesList.add(value.asString());
          }
        }

        if(!valuesList.isEmpty()) {
          elements.put(key, valuesList);
        } else {
          relations.put(key, values);
        }
      }

      return new IntermediateModel(metadata, elements, relations);
    }
  }
}
