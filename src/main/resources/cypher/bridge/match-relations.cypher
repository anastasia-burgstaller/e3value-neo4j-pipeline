// Select bridge model and original models
MATCH (b:BridgeModel {
    sourceModelKey: $sourceModelKey,
    targetModelKey: $targetModelKey
})

MATCH (b)-[:SOURCE_MODEL]->(em:Model)
MATCH (b)-[:TARGET_MODEL]->(am:Model)

// Select e3value relation
MATCH (er:performsValueActivity)-[:PART_OF]->(em)

MATCH (eActor:Actor)<-[:source]-
      (er)-[:target]->(eActivity:ValueActivity)

// Find existing actor correspondence
MATCH (eActor)<-[:MATCHES {role: 'source'}]-
      (m:Match {ruleId: 'R01'})-
      [:MATCHES {role: 'target'}]->(aActor:BusinessActor)

MATCH (m)-[:PART_OF]->(b)

// Select ArchiMate relation
MATCH (ar:Assignment)-[:PART_OF]->(am)

MATCH (aActor)<-[:source]-
      (ar)-[:target]->(aProcess:BusinessProcess)

// Compare activity and process names
WHERE trim(eActivity.name) <> ''
  AND toLower(trim(eActivity.name)) =
      toLower(trim(aProcess.name))

WITH DISTINCT b, er, ar, eActivity

// Create match node
MERGE (rm:Match {
    sourceModelKey: er.modelKey,
    targetModelKey: ar.modelKey,
    sourceId: er.id,
    targetId: ar.id,
    ruleId: 'R14'
})

ON CREATE SET rm.status = 'CANDIDATE'

SET rm.sourceType = 'performsValueActivity',
    rm.targetType = 'Assignment',
    rm.reason = 'Compatible relation types, matching actors and identical activity names',
    rm.reference = 'Own rule based on language specifications',
    rm.name = 'performsValueActivity - Assignment: '
              + eActivity.name

// Connect match to original relations
MERGE (rm)-[:MATCHES {role: 'source'}]->(er)
MERGE (rm)-[:MATCHES {role: 'target'}]->(ar)

// Assign match to bridge model
MERGE (rm)-[:PART_OF]->(b)

RETURN count(DISTINCT rm) AS matches