package e3value.model;

import java.util.Map;

public record Individual (
    String id,
    String name,
    Map<String, Object> properties
) {
}
