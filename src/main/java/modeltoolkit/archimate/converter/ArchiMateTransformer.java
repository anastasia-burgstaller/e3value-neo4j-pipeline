package modeltoolkit.archimate.converter;

import modeltoolkit.archimate.io.ArchiMateXmlReader;
import modeltoolkit.archimate.jaxb.v31.Access;
import modeltoolkit.archimate.jaxb.v31.Association;
import modeltoolkit.archimate.jaxb.v31.ElementType;
import modeltoolkit.archimate.jaxb.v31.ElementsType;
import modeltoolkit.archimate.jaxb.v31.Influence;
import modeltoolkit.archimate.jaxb.v31.ModelType;
import modeltoolkit.archimate.jaxb.v31.PropertiesType;
import modeltoolkit.archimate.jaxb.v31.PropertyDefinitionType;
import modeltoolkit.archimate.jaxb.v31.PropertyDefinitionsType;
import modeltoolkit.archimate.jaxb.v31.PropertyType;
import modeltoolkit.archimate.jaxb.v31.RelationshipType;
import modeltoolkit.archimate.jaxb.v31.RelationshipsType;
import modeltoolkit.standardized.Individual;
import modeltoolkit.standardized.IndividualType;
import modeltoolkit.standardized.ModelData;
import modeltoolkit.standardized.Participant;
import modeltoolkit.standardized.PropertyDefinition;
import modeltoolkit.standardized.Relation;
import modeltoolkit.standardized.RelationType;
import modeltoolkit.standardized.StandardizedJsonModel;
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

  private Individual createIndividual(ElementType element, Map<String, PropertyDefinition> definitions) {
    String id = element.getIdentifier();

    String name = LangStringUtils.resolvePreferredName(element.getNameGroup(), preferredLang);

    return new Individual(id, name, extractIndividualProperties(element, definitions));
  }

  public List<IndividualType> createIndividualTypes(Map<String, List<ElementType>> groups,
                                                   Map<String, PropertyDefinition> definitions) {
    List<IndividualType> individualTypes = new ArrayList<>();

    for(Map.Entry<String, List<ElementType>> entry : groups.entrySet()) {
      String type = entry.getKey();

      List<Individual> individuals = new ArrayList<>();

      for(ElementType element : entry.getValue()) {
        individuals.add(createIndividual(element, definitions));
      }

      individualTypes.add(new IndividualType(type, type, individuals));
    }
    return individualTypes;
  }

  public StandardizedJsonModel transform(ArchiMateXmlReader.UnmarshalResult input) {
    ModelType model = extractModelType(input.jaxbModel());

    Map<String, PropertyDefinition> definitions =
        convertPropertyDefinitions(model.getPropertyDefinitions());

    Map<String, Object> modelProperties =
        convertProperties(model.getProperties(), definitions);

    Map<String, List<ElementType>> individualGroups =
        groupIndividualsByType(model.getElements());

    List<IndividualType> individualTypes =
        createIndividualTypes(individualGroups, definitions);

    Map<String, List<RelationshipType>> relationshipGroups =
        groupRelationshipsByType(model.getRelationships());

    List<RelationType> relationTypes =
        createRelationTypes(relationshipGroups, definitions);

    ModelData modelData = new ModelData(model.getIdentifier(),
        LangStringUtils.resolvePreferredName(model.getNameGroup(), preferredLang),
        individualTypes,
        relationTypes,
        modelProperties,
        new ArrayList<>(definitions.values()));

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

  public Map<String, List<RelationshipType>> groupRelationshipsByType(RelationshipsType relationships) {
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

  private Relation createRelation(RelationshipType relationship, Map<String, PropertyDefinition> definitions) {
    String id = relationship.getIdentifier();

    String sourceId = resolveReferenceId(relationship.getSource());
    String targetId = resolveReferenceId(relationship.getTarget());

    List<Participant> participants = List.of(
        new Participant("source", sourceId),
        new Participant("target", targetId));

    return new Relation(id, participants, extractRelationProperties(relationship, definitions));
  }

  public List<RelationType> createRelationTypes(Map<String, List<RelationshipType>> groups,
                                                Map<String, PropertyDefinition> definitions) {
    List<RelationType> relationTypes = new ArrayList<>();

    for(Map.Entry<String, List<RelationshipType>> entry : groups.entrySet()) {
      String type = entry.getKey();

      List<Relation> relations = new ArrayList<>();

      for(RelationshipType relationship : entry.getValue()) {
        relations.add(createRelation(relationship, definitions));
      }

      relationTypes.add(new RelationType(type, relations));
    }
    return relationTypes;
  }

  private Map<String, Object> extractIndividualProperties(ElementType element, Map<String, PropertyDefinition> definitions) {
    Map<String, Object> properties = new LinkedHashMap<>();

    String documentation = LangStringUtils.resolvePreferredDocumentation(element.getDocumentation(), preferredLang);

    if(documentation != null) {
      properties.put("documentation", documentation);
    }

    properties.putAll(convertProperties(element.getProperties(), definitions));

    return properties;
  }

  private Map<String, Object> extractRelationProperties(RelationshipType relationship,
                                                        Map<String, PropertyDefinition> definitions) {
    Map<String, Object> properties = new LinkedHashMap<>();

    String name = LangStringUtils.resolvePreferredName(relationship.getNameGroup(), preferredLang);

    if(name != null) {
      properties.put("name", name);
    }

    String documentation = LangStringUtils.resolvePreferredDocumentation(relationship.getDocumentation(), preferredLang);

    if(documentation != null) {
      properties.put("documentation", documentation);
    }

    if(relationship instanceof Access access) {
      if(access.getAccessType() != null) {
        properties.put("accessType", access.getAccessType().value());
      }
    }

    if(relationship instanceof Association association) {
      properties.put("isDirected", association.isIsDirected());
    }

    if(relationship instanceof Influence influence) {
      if(influence.getModifier() != null) {
        properties.put("modifier", influence.getModifier());
      }
    }

    properties.putAll(convertProperties(relationship.getProperties(), definitions));

    return properties;
  }

  private PropertyDefinition convertPropertyDefinition(PropertyDefinitionType definition) {
    return new PropertyDefinition(
        definition.getIdentifier(),
        LangStringUtils.resolvePreferredName(definition.getNameGroup(), preferredLang),
        definition.getType().value()
    );
  }

  private Map<String, PropertyDefinition> convertPropertyDefinitions(PropertyDefinitionsType definitions) {
    Map<String, PropertyDefinition> properties = new LinkedHashMap<>();

    if(definitions == null) {
      return properties;
    }

    for(PropertyDefinitionType definition : definitions.getPropertyDefinition()) {
      PropertyDefinition converted = convertPropertyDefinition(definition);
      properties.put(converted.id(), converted);
    }
    return properties;
  }

  private Map<String, Object> convertProperties(PropertiesType properties, Map<String, PropertyDefinition> definitions) {
    Map<String, Object> result = new LinkedHashMap<>();

    if(properties == null) {
      return result;
    }

    for(PropertyType property : properties.getProperty()) {
      Object ref = property.getPropertyDefinitionRef();

      if(!(ref instanceof PropertyDefinitionType definition)) {
        throw new IllegalStateException(
            "Property reference resolved to unexpected type: "
                + (ref == null ? "null" : ref.getClass()));
      }
      String definitionId = definition.getIdentifier();

      if(!definitions.containsKey(definitionId)) {
        throw new IllegalStateException("Unknown property definition: " + definitionId);
      }

      String value = LangStringUtils.resolvePreferredValue(property.getValue(), preferredLang);

      result.put("custom__" + definitionId, value);
    }
    return result;
  }
}
