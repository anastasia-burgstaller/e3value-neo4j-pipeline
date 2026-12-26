// Select bridge model and original models
MATCH (b:BridgeModel {
    sourceModelKey: $sourceModelKey,
    targetModelKey: $targetModelKey
})

MATCH (b)-[:SOURCE_MODEL]->(em:Model)
MATCH (b)-[:TARGET_MODEL]->(am:Model)

// Select e3value ValueTransfer
MATCH (v:ValueTransfer)-[:PART_OF]->(em)

// Resolve source container
MATCH (v)<-[:target]-
      (:ofSourceValueTransfer)-[:source]->
      (sp:ValuePort)

MATCH (sp)<-[:target]-
      (:consistsOfValuePort)-[:source]->
      (:ValueOffering)<-[:target]-
      (:consistsOfValueOffering)-[:source]->
      (:ValueInterface)<-[:source]-
      (:assignedToContainer)-[:target]->
      (sc:GraphNode)

// Resolve target container
MATCH (v)<-[:target]-
      (:ofDestinationValueTransfer)-[:source]->
      (tp:ValuePort)

MATCH (tp)<-[:target]-
      (:consistsOfValuePort)-[:source]->
      (:ValueOffering)<-[:target]-
      (:consistsOfValueOffering)-[:source]->
      (:ValueInterface)<-[:source]-
      (:assignedToContainer)-[:target]->
      (tc:GraphNode)

// Resolve responsible actors
OPTIONAL MATCH (sc:ValueActivity)<-[:target]-
               (:performsValueActivity)-[:source]->
               (sa:GraphNode)

OPTIONAL MATCH (tc:ValueActivity)<-[:target]-
               (:performsValueActivity)-[:source]->
               (ta:GraphNode)

WITH b, am, v,
     coalesce(sa, sc) AS eSource,
     coalesce(ta, tc) AS eTarget

// Exclude internal transfers
WHERE eSource <> eTarget

// Find existing source correspondence
MATCH (eSource)<-[:MATCHES {role: 'source'}]-
      (sm:Match)-[:MATCHES {role: 'target'}]->
      (aSource:BusinessActor)

MATCH (sm)-[:PART_OF]->(b)

// Find existing target correspondence
MATCH (eTarget)<-[:MATCHES {role: 'source'}]-
      (tm:Match)-[:MATCHES {role: 'target'}]->
      (aTarget:BusinessActor)

MATCH (tm)-[:PART_OF]->(b)

// Find corresponding ArchiMate Flow
MATCH (aSource)<-[:source]-
      (f:Flow)-[:target]->(aTarget)

MATCH (f)-[:PART_OF]->(am)

WITH DISTINCT b, v, f

// Create match node
MERGE (m:Match {
    sourceModelKey: v.modelKey,
    targetModelKey: f.modelKey,
    sourceId: v.id,
    targetId: f.id,
    ruleId: 'R08'
})

ON CREATE SET m.status = 'CANDIDATE'

SET m.sourceType = 'ValueTransfer',
    m.targetType = 'Flow',
    m.reason = 'Compatible types, matching endpoints and matching transfer direction',
    m.reference = 'Engelsman2022-G8',
    m.name = coalesce(v.name, v.displayName)
             + ' - ' +
             coalesce(f.prop__name, f.displayName)

// Connect match to original elements
MERGE (m)-[:MATCHES {role: 'source'}]->(v)
MERGE (m)-[:MATCHES {role: 'target'}]->(f)

// Assign match to bridge model
MERGE (m)-[:PART_OF]->(b)

RETURN count(DISTINCT m) AS matches