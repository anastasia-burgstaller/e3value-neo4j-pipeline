package e3value.Cypher;

import java.util.Map;

public record CypherStatement(String cypher, Map<String, Object> parameters) {
}
