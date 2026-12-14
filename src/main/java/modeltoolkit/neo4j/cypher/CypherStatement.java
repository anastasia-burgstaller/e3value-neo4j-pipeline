package modeltoolkit.neo4j.cypher;

import java.util.Map;

public record CypherStatement(String cypher, Map<String, Object> parameters) {
}
