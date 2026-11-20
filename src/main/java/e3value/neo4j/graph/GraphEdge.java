package e3value.neo4j.graph;

public record GraphEdge (String id,
                         String name,
                         String sourceId,
                         String targetId
) {}
