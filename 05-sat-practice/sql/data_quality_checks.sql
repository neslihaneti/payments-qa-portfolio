-- Data-quality rules for exam_results, run by hand.
-- Each query returns the rows that BREAK a rule, so the expected result is always empty.

-- 1. stored score does not match correct / total (catches the truncated 66.00)
SELECT exam_id, student, correct, total, score
FROM exam_results
WHERE score <> ROUND(correct * 100.0 / total, 2);

-- 2. score outside 0-100
SELECT exam_id, score FROM exam_results WHERE score < 0 OR score > 100;

-- 3. more correct answers than questions
SELECT exam_id, correct, total FROM exam_results WHERE correct > total;

-- 4. missing mandatory data
SELECT exam_id FROM exam_results WHERE student IS NULL OR score IS NULL;
