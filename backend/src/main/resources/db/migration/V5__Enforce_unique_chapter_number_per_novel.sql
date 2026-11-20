-- Preflight (run separately before deployment to identify existing conflicts):
-- SELECT novel_id, chapter_number, COUNT(*) AS duplicate_count
-- FROM chapters
-- GROUP BY novel_id, chapter_number
-- HAVING COUNT(*) > 1;
--
-- Do not delete or merge conflicting rows. If duplicates exist, this ALTER fails
-- without changing chapter data; resolve them through an explicitly reviewed process.
ALTER TABLE chapters
    ADD CONSTRAINT uk_chapters_novel_number UNIQUE (novel_id, chapter_number);
