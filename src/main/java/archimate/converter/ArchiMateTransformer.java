package archimate.converter;

import archimate.io.ArchiMateXmlReader;
import archimate.jaxb.v31.ElementType;
import archimate.jaxb.v31.ElementsType;
import archimate.jaxb.v31.ModelType;
import archimate.jaxb.v31.RelationshipType;
import archimate.jaxb.v31.RelationshipsType;
import e3value.standardized.Individual;
import e3value.standardized.IndividualType;
import e3value.standardized.ModelData;
import e3value.standardized.Participant;
import e3value.standardized.Relation;
import e3value.standardized.RelationType;
import e3value.standardized.StandardizedJsonModel;
import jakarta.xml.bind.JAXBElement;

import java.util.ArrayList;
import java.util.HashMap;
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

    Map<String, List<ElementType>> individualGroups = groupIndividualsByType(model.getElements());

    List<IndividualType> individualTypes = createIndividualType(individualGroups);

    Map<String, List<RelationshipType>> relationshipGroups = groupRelationshipByType(model.getRelationships());

    List<RelationType> relationTypes = createRelationTypes(relationshipGroups);

    ModelData modelData = new ModelData(model.getIdentifier(),
        LangStringUtils.resolvePreferredName(model.getNameGroup(), preferredLang),
        individualTypes,
        relationTypes);

    return new StandardizedJsonModel("ArchiMate", input.version().getValue(), null, modelData);
  }

  private String resolveReferenceId(Object ref) {
    if (!(ref instanceof ElementType)) {
      throw new IllegalStateException(
          "Relationship source/target resolved to unexpected type: "
              + (ref == null ? "null" : ref.getClass())
      );
    }
    return  ((ElementType) ref).getIdentifier();
  }

  public Map<String, List<RelationshipType>> groupRelationshipByType(RelationshipsType relationships) {
    Map<String, List<RelationshipType>> groups = new LinkedHashMap<>();

    if(relationships == null) {
      return groups;
    }

    for(RelationshipType relationship : relationships.getRelationship()) {
      String type = relationship.getClass().getSimpleName();
      groups.computeIfAbsent(type, k -> new ArrayList<>()).add(relationship);
    }

    return groups;
  }

  private Relation createRelation(RelationshipType relationship) {
    String id = relationship.getIdentifier();

    String sourceId = resolveReferenceId(relationship.getSource());
    String targetId = resolveReferenceId(relationship.getTarget());

    List<Participant> participants = List.of(
        new Participant("source", sourceId),
        new Participant("target", targetId));

    Map<String, Object> properties = new LinkedHashMap<>();

    String name = LangStringUtils.resolvePreferredName(relationship.getNameGroup(), preferredLang);

    if(name != null) {
      properties.put("name", name);
    }

    return new Relation(id, participants, properties);
  }

  public List<RelationType> createRelationTypes(Map<String, List<RelationshipType>> groups) {
    List<RelationType> relationTypes = new ArrayList<>();

    for(Map.Entry<String, List<RelationshipType>> entry : groups.entrySet()) {
      String type = entry.getKey();

      List<Relation> relations = new ArrayList<>();

      for(RelationshipType relationship : entry.getValue()) {
        relations.add(createRelation(relationship));
      }

      relationTypes.add(new RelationType(type, relations));
    }
    return relationTypes;
  }
}
