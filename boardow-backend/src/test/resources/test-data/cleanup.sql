-- Cleanup script for Integration Tests.
-- Deletes all rows from tables used by API endpoints.

-- Order of deletion should respect FK constraints (child -> parent).

DELETE FROM board_game_orders;
DELETE FROM orders;
DELETE FROM users;
DELETE FROM addresses;
DELETE FROM inventory_records;
DELETE FROM board_games;




-- If there are other tables loaded by Liquibase and referenced by FKs,
-- add deletions here to keep the DB clean between tests.



