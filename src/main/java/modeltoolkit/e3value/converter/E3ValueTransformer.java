package modeltoolkit.e3value.converter;

import modeltoolkit.standardized.Individual;
import modeltoolkit.standardized.IndividualType;
import modeltoolkit.standardized.StandardizedJsonModel;
import modeltoolkit.standardized.ModelData;
import modeltoolkit.standardized.Participant;
import modeltoolkit.standardized.Relation;
import modeltoolkit.standardized.RelationType;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class E3ValueTransformer {

  public Map<String, JsonNode> collectIndividuals(JsonNode model) {
    Map<String, JsonNode> individuals = new LinkedHashMap<String, JsonNode>();

    collectIndividualsRecursively(model, individuals);

    return individuals;
  }

  public Map<String, List<JsonNode>> groupIndividualsByType(Map<String, JsonNode> individuals) {
    Map<String, List<JsonNode>> groups = new LinkedHashMap<String, List<JsonNode>>();

    for(JsonNode node : individuals.values()) {
      String originalType = node.get("@type").asString();

      groups.computeIfAbsent(originalType, k -> new ArrayList<JsonNode>()).add(node);
    }
    return groups;
  }

  public List<IndividualType> createIndividualTypes(Map<String, List<JsonNode>> groups) {
    List<IndividualType> individualTypes = new ArrayList<>();

    for(Map.Entry<String, List<JsonNode>> entry : groups.entrySet()) {
      String originalType = entry.getKey();

      String type = originalType.substring(originalType.lastIndexOf(".") + 1);

      List<Individual> individuals = new ArrayList<>();

      for(JsonNode node : entry.getValue()) {
        individuals.add(createIndividual(node));
      }

      individualTypes.add(new IndividualType(type, originalType, individuals));
    }

    return individualTypes;
  }

  public Map<String, List<Relation>> collectRelations(Map<String, JsonNode> individuals) {
    Map<String, List<Relation>> relations = new LinkedHashMap<>();

    for(Map.Entry<String, JsonNode> entry : individuals.entrySet()) {
      String sourceId = entry.getKey();
      JsonNode node = entry.getValue();

      for(E3ValueRelationType relationType : E3ValueRelationType.values()) {

        String field = relationType.getJsonField();
        JsonNode value = node.get(field);

        if(value == null || value.isNull()) {
          continue;
        }

        if(value.isArray()) {
          for(JsonNode arrayNode : value) {
            addRelation(relations, field, sourceId, arrayNode, individuals);
          }
        } else {
          addRelation(relations, field, sourceId, value, individuals);
        }
      }
    }
    return relations;
  }

  public List<RelationType> createRelationTypes(Map<String, List<Relation>> relationsGroups) {
    List<RelationType> relationTypes = new ArrayList<>();

    for(Map.Entry<String, List<Relation>> entry : relationsGroups.entrySet()) {
      String type = entry.getKey();

      relationTypes.add(new RelationType(type, entry.getValue()));
    }
    return relationTypes;
  }

  public StandardizedJsonModel transform(JsonNode input) {
    Map<String, JsonNode> individuals = collectIndividuals(input);

    Map<String, List<JsonNode>> groups = groupIndividualsByType(individuals);

    List<IndividualType> individualTypes = createIndividualTypes(groups);

    Map<String, List<Relation>> groupedRelations = collectRelations(individuals);

    List<RelationType> relationTypes = createRelationTypes(groupedRelations);

    ModelData modelData = new ModelData(
        input.path("id").asString(),
        input.path("name").asString(),
        individualTypes,
        relationTypes
    );

    return new StandardizedJsonModel(
        "modeltoolkit/e3value",
        null,
        null,
        modelData
    );
  }

  public Set<String> findUnknownFields(Map<String, JsonNode> individuals) {
    Set<String> unknownFields = new LinkedHashSet<String>();

    for(JsonNode node : individuals.values()) {
      Iterator<Map.Entry<String, JsonNode>> fields = node.properties().iterator();

      while(fields.hasNext()) {
        Map.Entry<String, JsonNode> field = fields.next();

        String key = field.getKey();
        JsonNode value = field.getValue();

        if(key.equals("id") || key.equals("name") || key.equals("@type")) {
          continue;
        }

        if(E3ValueRelationType.fromJsonField(key).isPresent()) {
          continue;
        }

        if(value.isValueNode()) {
          continue;
        }

        unknownFields.add(key);
      }
    }
    return unknownFields;
  }

  private void collectIndividualsRecursively(JsonNode node, Map<String, JsonNode> individuals) {
    if(node == null || node.isNull()) return;

    if(node.isArray()) {
      for(JsonNode child : node) {
        collectIndividualsRecursively(child, individuals);
      }
      return;
    }

    if(!node.isObject()) {
      return;
    }

    JsonNode idNode = node.get("id");
    JsonNode typeNode = node.get("@type");

    if(idNode != null && typeNode != null && !idNode.isNull() && typeNode.isString() &&
        !typeNode.asString().equals("nl.thevalueengineers.ecosphere.e3value.metamodel.modelelement.Model")) {

      String id = idNode.asString();

      JsonNode existing = individuals.putIfAbsent(id, node);

      if(existing != null && !existing.equals(node)) {
        throw new IllegalArgumentException("Id " + id + " already exists");
      }
    }

    Iterator<Map.Entry<String, JsonNode>> fields = node.properties().iterator();

    while(fields.hasNext()) {
      Map.Entry<String, JsonNode> field = fields.next();
      collectIndividualsRecursively(field.getValue(), individuals);
    }
  }

  private Map<String, Object> extractProperties(JsonNode node) {
    Map<String, Object> properties = new LinkedHashMap<String, Object>();

    Iterator<Map.Entry<String, JsonNode>> fields = node.properties().iterator();

    while(fields.hasNext()) {
      Map.Entry<String, JsonNode> field = fields.next();
      String key = field.getKey();
      JsonNode value = field.getValue();

      if(key.equals("id") || key.equals("name") || key.equals("@type")) {
        continue;
      }

      if(value.isObject() || value.isArray()) {
        continue;
      }

      if (E3ValueRelationType.fromJsonField(key).isPresent()) {
        continue;
      }

      if(value.isNull()) {
        properties.put(key, null);
      } else if (value.isString()) {
        properties.put(key, value.asString());
      } else if (value.isBoolean()) {
        properties.put(key, value.booleanValue());
      } else if (value.isNumber()) {
        properties.put(key, value.numberValue());
      }
    }
    return properties;
  }

  private Individual createIndividual(JsonNode node) {
    String id = node.path("id").asString();

    JsonNode nameNode = node.get("name");
    String name = nameNode == null || nameNode.isNull() ? null : nameNode.asString();

    Map<String, Object> properties = extractProperties(node);

    return new Individual(id, name, properties);
  }

  private void addRelation(Map<String,
                               List <Relation>> relations,
                           String relationType,
                           String sourceId,
                           JsonNode target,
                           Map<String, JsonNode> individuals) {
    String targetId;

    if(target.isObject()) {
      JsonNode idNode = target.get("id");

      if(idNode == null || idNode.isNull()) {
        throw new IllegalArgumentException("Relation target has no ID: " + target);
      }

      targetId = idNode.asString();

    } else if (target.isString() || target.isNumber()) {
      targetId = target.asString();
    } else {
      throw new IllegalArgumentException("Unsupported relation: " + target);
    }

    if(!individuals.containsKey(targetId)) {
      throw new IllegalArgumentException("Unkown relation target: " + targetId);
    }

    String relationId = relationType + ":" + sourceId + ":" + targetId;

    Relation relation = new Relation(
        relationId,
        List.of(
            new Participant("source", sourceId),
            new Participant("target", targetId)
        ),
        Map.of()
    );

    List<Relation> relationList = relations.computeIfAbsent(relationType, k -> new ArrayList<>());

    boolean exists = relationList.stream().anyMatch(existing -> existing.id().equals(relationId));

    if(!exists) {
      relationList.add(relation);
    }
  }
}
