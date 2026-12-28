CALL {
    // MATCH: Export existing correspondences
    MATCH (b:BridgeModel {
        sourceModelKey: $sourceModelKey,
        targetModelKey: $targetModelKey
    })

    MATCH (m:Match)-[:PART_OF]->(b)

    MATCH (m)-[:MATCHES {role: 'source'}]->(e:GraphNode)
    MATCH (m)-[:MATCHES {role: 'target'}]->(a:GraphNode)

    RETURN
        'MATCH' AS classification,
        m.ruleId AS ruleId,

        b.sourceModelKey AS sourceModelKey,
        e.id AS sourceId,
        m.sourceType AS sourceType,
        coalesce(e.name, e.prop__name, e.displayName) AS sourceName,
        e.nodeKind AS sourceKind,

        b.targetModelKey AS targetModelKey,
        a.id AS targetId,
        m.targetType AS targetType,
        coalesce(a.name, a.prop__name, a.displayName) AS targetName,
        a.nodeKind AS targetKind,

        m.reason AS reason,
        m.status AS status

    UNION ALL

    // NO_MATCH: Find unmatched elements in both models
    MATCH (b:BridgeModel {
        sourceModelKey: $sourceModelKey,
        targetModelKey: $targetModelKey
    })

    MATCH (b)-[modelRole:SOURCE_MODEL|TARGET_MODEL]->
          (model:Model)<-[:PART_OF]-(n:GraphNode)

    WHERE NOT EXISTS {
        MATCH (n)<-[:MATCHES]-(m:Match)-[:PART_OF]->(b)
    }

    WITH b, n,
         type(modelRole) = 'SOURCE_MODEL' AS isSource,
         head([
             label IN labels(n)
             WHERE label <> 'GraphNode'
         ]) AS elementType

    // Determine why no match was found
    // Determine why no match was found
    WITH b, n, isSource, elementType,

        CASE
            // R08: Exclude internal value transfers
            WHEN isSource
                AND elementType = 'ValueTransfer'
                AND EXISTS {
                    MATCH (n)<-[:target]-
                          (:ofSourceValueTransfer)-[:source]->
                          (sp:ValuePort)

                    MATCH (sp)<-[:target]-
                          (:consistsOfValuePort)-[:source]->
                          (:ValueOffering)<-[:target]-
                          (:consistsOfValueOffering)-[:source]->
                          (:ValueInterface)<-[:source]-
                          (:assignedToContainer)-[:target]->
                          (sc:GraphNode)

                    MATCH (n)<-[:target]-
                          (:ofDestinationValueTransfer)-[:source]->
                          (tp:ValuePort)

                    MATCH (tp)<-[:target]-
                          (:consistsOfValuePort)-[:source]->
                          (:ValueOffering)<-[:target]-
                          (:consistsOfValueOffering)-[:source]->
                          (:ValueInterface)<-[:source]-
                          (:assignedToContainer)-[:target]->
                          (tc:GraphNode)

                    OPTIONAL MATCH (sc:ValueActivity)<-[:target]-
                        (:performsValueActivity)-[:source]->
                        (sa:GraphNode)

                    OPTIONAL MATCH (tc:ValueActivity)<-[:target]-
                        (:performsValueActivity)-[:source]->
                        (ta:GraphNode)

                    WITH collect(DISTINCT [
                        coalesce(sa, sc),
                        coalesce(ta, tc)
                    ]) AS endpoints

                    WHERE size(endpoints) > 0
                      AND all(pair IN endpoints
                              WHERE pair[0] = pair[1])
                    RETURN endpoints
                }
            THEN 'OUT_OF_SCOPE'

            // R08: Only flows between BusinessActors
            WHEN NOT isSource
                AND elementType = 'Flow'
                AND NOT EXISTS {
                    MATCH (:BusinessActor)<-[:source]-
                          (n)-[:target]->(:BusinessActor)
                }
            THEN 'OUT_OF_SCOPE'

            // R14: Only Actor to ValueActivity relations
            WHEN isSource
                AND elementType = 'performsValueActivity'
                AND NOT EXISTS {
                    MATCH (:Actor)<-[:source]-
                          (n)-[:target]->(:ValueActivity)
                }
            THEN 'OUT_OF_SCOPE'

            // R14: Only BusinessActor to BusinessProcess assignments
            WHEN NOT isSource
                AND elementType = 'Assignment'
                AND NOT EXISTS {
                    MATCH (:BusinessActor)<-[:source]-
                          (n)-[:target]->(:BusinessProcess)
                }
            THEN 'OUT_OF_SCOPE'

            // Matching rule exists for the e3value element
            WHEN isSource AND elementType IN [
                'Actor',
                'MarketSegment',
                'ValueActivity',
                'CustomerNeed',
                'Partnership',
                'ValueTransfer',
                'performsValueActivity'
            ]
            THEN 'NO_CANDIDATE_FOUND'

            // Matching rule exists for the ArchiMate element
            WHEN NOT isSource AND elementType IN [
                'BusinessActor',
                'Stakeholder',
                'BusinessService',
                'Goal',
                'BusinessCollaboration',
                'Flow',
                'Assignment'
            ]
            THEN 'NO_CANDIDATE_FOUND'

            ELSE 'NO_RULE_DEFINED'

        END AS unmatchedReason

    RETURN
        'NO_MATCH' AS classification,
        null AS ruleId,

        b.sourceModelKey AS sourceModelKey,

        CASE WHEN isSource
            THEN n.id ELSE null
        END AS sourceId,

        CASE WHEN isSource
            THEN elementType ELSE null
        END AS sourceType,

        CASE WHEN isSource
            THEN coalesce(n.name, n.prop__name, n.displayName)
            ELSE null
        END AS sourceName,

        CASE WHEN isSource
            THEN n.nodeKind ELSE null
        END AS sourceKind,

        b.targetModelKey AS targetModelKey,

        CASE WHEN NOT isSource
            THEN n.id ELSE null
        END AS targetId,

        CASE WHEN NOT isSource
            THEN elementType ELSE null
        END AS targetType,

        CASE WHEN NOT isSource
            THEN coalesce(n.name, n.prop__name, n.displayName)
            ELSE null
        END AS targetName,

        CASE WHEN NOT isSource
            THEN n.nodeKind ELSE null
        END AS targetKind,

        unmatchedReason AS reason,
        null AS status
}

RETURN *
ORDER BY classification, ruleId, sourceName,
         targetName, sourceId, targetId