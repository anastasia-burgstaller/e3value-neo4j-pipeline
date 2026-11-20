package e3value.model;

import java.util.List;

public record RelationType (
    String type,
    String originalType,
    List<Relation> relations
) {
}
