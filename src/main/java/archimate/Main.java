package archimate;

import archimate.converter.ArchiMateTransformer;
import archimate.io.ArchiMateXmlReader;
import archimate.jaxb.v31.ModelType;
import e3value.io.JsonWriter;
import jakarta.xml.bind.JAXBElement;

import java.io.File;
import java.nio.file.Path;

public class Main {

  public static void main(String[] args) throws Exception {

    File input = new File(
        "src/main/resources/examples/archimate/sample-model.xml"
    );

    var result = ArchiMateXmlReader.unmarshal(input);

    ArchiMateTransformer transformer =
        new ArchiMateTransformer();

    var standardizedModel = transformer.transform(result);

    JsonWriter writer = new JsonWriter();

    writer.write(
        standardizedModel,
        Path.of("target/archimate-standardized.json")
    );

    System.out.println("Transformation completed!");
  }
}