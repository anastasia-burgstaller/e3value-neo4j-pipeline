package e3value.standardized;

import java.util.List;

public record ModelData(
    String id,
    String name,
    List<IndividualType> individualTypes,
    List<RelationType> relationTypes
) {
}
