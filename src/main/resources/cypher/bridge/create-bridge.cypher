MATCH (e:Model {
    modelKey: $sourceModelKey,
    language: 'modeltoolkit/e3value'
})

MATCH (a:Model {
    modelKey: $targetModelKey,
    language: 'ArchiMate'
})

MERGE (b:BridgeModel {
    sourceModelKey: e.modelKey,
    targetModelKey: a.modelKey
})

ON CREATE SET b.name = e.name + ' - ' + a.name

MERGE (b)-[:SOURCE_MODEL]->(e)
MERGE (b)-[:TARGET_MODEL]->(a)

RETURN b.name AS name