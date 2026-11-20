package e3value.model;

import java.util.List;
import java.util.Map;

public record Relation (
    String id,
    List<Participant> participants,
    Map<String, Object> properties
) {
}
