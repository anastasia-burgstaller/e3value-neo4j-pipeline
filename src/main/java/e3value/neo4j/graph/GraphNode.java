package e3value.neo4j.graph;

import java.util.Map;

public record GraphNode(String id,
                        String name,
                        String type,
                        Map<String, Object> properties
) {}
