package modeltoolkit.e3value.converter;

import java.util.Arrays;
import java.util.Optional;

public enum E3ValueRelationType {

  OF_VALUE_PORT("ofValuePort"),
  OF_DESTINATION_VALUE_TRANSFER("ofDestinationValueTransfer"),
  OF_SOURCE_VALUE_TRANSFER("ofSourceValueTransfer"),
  CONTAINS_MARKET_SEGMENT("containsMarketSegment"),
  CONTAINS_ACTOR("containsActor"),
  PERFORMS_VALUE_ACTIVITY("performsValueActivity"),
  IN_MARKET_SEGMENT("inMarketSegment"),
  IS_CONTAINED_BY_CONTAINER("isContainedByContainer"),
  ASSIGNED_TO_CONTAINER("assignedToContainer"),
  WITH_DEPENDENCY_CONNECTION_POINT("withDependencyConnectionPoint"),
  CONSISTS_OF_VALUE_OFFERING("consistsOfValueOffering"),
  CONSISTS_OF_VALUE_PORT("consistsOfValuePort"),
  WITH_BASE_DEPENDENCY_CONNECTION_POINT("withBaseDependencyConnectionPoint"),
  WITH_NON_BASE_DEPENDENCY_CONNECTION_POINT("withNonBaseDependencyConnectionPoint"),
  WITH_FIRST_DEPENDENCY_CONNECTION_POINT("withFirstDependencyConnectionPoint"),
  WITH_SECOND_DEPENDENCY_CONNECTION_POINT("withSecondDependencyConnectionPoint"),
  WITH_VALUE_TRANSFER("withValueTransfer"),
  WITH_FORMULA("withFormula");

  private final String jsonField;

  E3ValueRelationType(String jsonField) {
    this.jsonField = jsonField;
  }

  public String getJsonField() {
    return jsonField;
  }

  public static Optional<E3ValueRelationType> fromJsonField(String jsonField) {
    return Arrays.stream(values()).filter(type -> type.getJsonField().equals(jsonField)).findFirst();
  }
}
