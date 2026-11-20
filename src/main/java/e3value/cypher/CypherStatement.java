package e3value.cypher;

import java.util.Map;

public record CypherStatement(String cypher, Map<String, Object> parameters) {
}
