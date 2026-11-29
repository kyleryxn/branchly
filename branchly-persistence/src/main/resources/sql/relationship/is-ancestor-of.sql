-- Is :ancestor a parent, grandparent, ... of :descendant within :treeId?
-- Walks parent-child edges upward from :descendant.
-- UNION (not UNION ALL) drops repeated rows, so the walk terminates even on bad data.
WITH RECURSIVE ancestors(person_id) AS (
    SELECT person_a_id FROM relationship
     WHERE tree_id = :treeId AND type = 'PARENT_CHILD' AND person_b_id = :descendant
    UNION
    SELECT r.person_a_id FROM relationship r
      JOIN ancestors a ON r.person_b_id = a.person_id
     WHERE r.tree_id = :treeId AND r.type = 'PARENT_CHILD'
)
SELECT EXISTS (SELECT 1 FROM ancestors WHERE person_id = :ancestor)
