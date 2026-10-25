package e3value;

import java.io.IOException;

public class Main {

  public static void main(String[] args) throws IOException {
    JsonReader jsonReader = new JsonReader();
    GraphMapper graphMapper = new GraphMapper(jsonReader.read());
    graphMapper.map();
  }
}