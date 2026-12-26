UNWIND [
  {id: 'R01', source: 'Actor', target: 'BusinessActor'},

  {id: 'R02', source: 'Actor', target: 'Stakeholder'},

  {id: 'R03', source: 'MarketSegment', target: 'BusinessActor'},

  {id: 'R04', source: 'MarketSegment', target: 'Stakeholder'},

  {id: 'R05', source: 'ValueActivity', target: 'BusinessService'},

  {id: 'R06', source: 'CustomerNeed', target: 'Goal'},

  {id: 'R07', source: 'Partnership', target: 'BusinessCollaboration'}
] AS rule

MATCH (b:BridgeModel {
sourceModelKey: $sourceModelKey,
targetModelKey: $targetModelKey
})

MATCH (b)-[:SOURCE_MODEL]->(em:Model)
MATCH (b)-[:TARGET_MODEL]->(am:Model)

MATCH (e:GraphNode)-[:PART_OF]->(em)
WHERE e.nodeKind = 'INDIVIDUAL'
AND rule.source IN labels(e)

MATCH (a:GraphNode)-[:PART_OF]->(am)
WHERE a.nodeKind = 'INDIVIDUAL'
AND rule.target IN labels(a)
AND trim(e.name) <> ''
AND toLower(trim(e.name)) = toLower(trim(a.name))

MERGE (m:Match {
    sourceModelKey: e.modelKey,
    targetModelKey: a.modelKey,
    sourceId: e.id,
    targetId: a.id,
    ruleId: rule.id
  })

  ON CREATE SET m.status = 'CANDIDATE'

SET m.sourceType = rule.source,
m.targetType = rule.target,
m.reason = 'Compatible types and identical normalized names',
m.reference = rule.reference,
m.name = e.name + ' - ' + a.name

MERGE (m)-[:MATCHES {role: 'source'}]->(e)
MERGE (m)-[:MATCHES {role: 'target'}]->(a)

MERGE (m)-[:PART_OF]->(b)

RETURN count(DISTINCT m) AS matches