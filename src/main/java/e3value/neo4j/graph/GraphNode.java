package e3value.neo4j.graph;

import java.util.Map;

public record GraphNode(String id,
                        String name,
                        String type,
                        String originalType,
                        GraphNodeKind kind,
                        Map<String, Object> properties
) {}
