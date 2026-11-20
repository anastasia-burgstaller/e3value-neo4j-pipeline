package e3value.standardized;

import java.util.List;

public record RelationType (
    String type,
    List<Relation> relations
) {
}
