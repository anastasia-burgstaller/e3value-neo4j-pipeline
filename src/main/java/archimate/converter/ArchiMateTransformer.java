package archimate.converter;

import archimate.io.ArchiMateXmlReader;
import archimate.jaxb.v31.ElementType;
import archimate.jaxb.v31.ElementsType;
import archimate.jaxb.v31.ModelType;
import e3value.standardized.Individual;
import e3value.standardized.IndividualType;
import e3value.standardized.ModelData;
import e3value.standardized.StandardizedJsonModel;
import jakarta.xml.bind.JAXBElement;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ArchiMateTransformer {

  private final String preferredLang;

  public ArchiMateTransformer() {
    this.preferredLang = "en";
  }

  public ArchiMateTransformer(String preferredLang) {
    this.preferredLang = preferredLang;
  }

  private ModelType extractModelType(Object unmarshalled) {
    Object candidate = (unmarshalled instanceof JAXBElement<?> element) ? element.getValue() : unmarshalled;

    if(candidate instanceof ModelType modelType) {
      return modelType;
    }

    throw new IllegalArgumentException("Expected root element of ModelType but got" + candidate.getClass());
  }

  public Map<String, List<ElementType>> groupIndividualsByType(ElementsType elements) {
    Map<String, List<ElementType>> groups = new LinkedHashMap<>();

    if(elements == null) {
      return groups;
    }

    for(ElementType element : elements.getElement()) {
      String type = element.getClass().getSimpleName();

      groups.computeIfAbsent(type, k -> new ArrayList<>()).add(element);
    }

    return groups;
  }

  private Individual createIndividual(ElementType element) {
    String id = element.getIdentifier();

    String name = LangStringUtils.resolvePreferredName(element.getNameGroup(), preferredLang);

    return new Individual(id, name, Map.of());
  }

  public List<IndividualType> createIndividualType(Map<String, List<ElementType>> groups) {
    List<IndividualType> individualTypes = new ArrayList<>();

    for(Map.Entry<String, List<ElementType>> entry : groups.entrySet()) {
      String type = entry.getKey();

      List<Individual> individuals = new ArrayList<>();

      for(ElementType element : entry.getValue()) {
        individuals.add(createIndividual(element));
      }

      individualTypes.add(new IndividualType(type, type, individuals));
    }
    return individualTypes;
  }

  public StandardizedJsonModel transform(ArchiMateXmlReader.UnmarshalResult input) {
    ModelType model = extractModelType(input.jaxbModel());

    Map<String, List<ElementType>> groups = groupIndividualsByType(model.getElements());

    List<IndividualType> individualTypes = createIndividualType(groups);

    ModelData modelData = new ModelData(model.getIdentifier(),
        LangStringUtils.resolvePreferredName(model.getNameGroup(), preferredLang),
        individualTypes,
        List.of());

    return new StandardizedJsonModel("ArchiMate", input.version().getValue(), null, modelData);
  }
}
