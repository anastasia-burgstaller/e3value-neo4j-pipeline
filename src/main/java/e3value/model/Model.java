package e3value.model;

import java.util.List;

public record Model(
    String id,
    String name,
    List<IndividualType> individualTypes,
    List<RelationType> relationTypes
) {
}
