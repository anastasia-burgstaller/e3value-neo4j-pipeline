package e3value.graph;

import java.util.List;
import java.util.Map;

public record GraphModel(String id,
                         String name,
                         Map<String, String> metadata,
                         List<GraphNode> nodes,
                         List<GraphEdge> edges
) {}
