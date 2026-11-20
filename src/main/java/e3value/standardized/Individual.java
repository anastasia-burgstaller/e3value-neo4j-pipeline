package e3value.standardized;

import java.util.Map;

public record Individual (
    String id,
    String name,
    Map<String, Object> properties
) {
}
