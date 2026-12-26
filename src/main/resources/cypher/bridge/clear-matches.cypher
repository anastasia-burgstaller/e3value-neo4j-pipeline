MATCH (b:BridgeModel {
    sourceModelKey: $sourceModelKey,
    targetModelKey: $targetModelKey
})

MATCH (m:Match)-[:PART_OF]->(b)

DETACH DELETE m