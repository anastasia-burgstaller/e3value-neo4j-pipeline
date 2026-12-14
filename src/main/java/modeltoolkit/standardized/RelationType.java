package modeltoolkit.standardized;

import java.util.List;

public record RelationType (
    String type,
    List<Relation> relations
) {
}
