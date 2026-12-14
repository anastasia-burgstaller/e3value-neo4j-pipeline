package modeltoolkit.standardized;

import java.util.List;
import java.util.Map;

public record ModelData(
    String id,
    String name,
    List<IndividualType> individualTypes,
    List<RelationType> relationTypes,
    Map<String, Object> properties,
    List<PropertyDefinition> propertyDefinitions
) {

  public ModelData {
    if(properties == null) {
      properties = Map.of();
    }

    if(propertyDefinitions == null) {
      propertyDefinitions = List.of();
    }
  }

  public ModelData(
      String id,
      String name,
      List<IndividualType> individualTypes,
      List<RelationType> relationTypes
  ) {
    this(
        id,
        name,
        individualTypes,
        relationTypes,
        Map.of(),
        List.of()
    );
  }
}
