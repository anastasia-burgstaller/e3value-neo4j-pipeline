package modeltoolkit.neo4j.graph;

import modeltoolkit.standardized.PropertyDefinition;

import java.util.List;
import java.util.Map;

public record GraphModel(String id,
                         String name,
                         Map<String, String> metadata,
                         List<GraphNode> nodes,
                         List<GraphEdge> edges,
                         Map<String, Object> properties,
                         List<PropertyDefinition> propertyDefinitions
) {}
