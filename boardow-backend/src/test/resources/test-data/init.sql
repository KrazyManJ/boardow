-- Test dataset initialization for Integration Tests.
-- Must match Liquibase schema (see migrations/000-init.xml).

-- Insert board games
INSERT INTO board_games (
    board_game_id,
    details_name,
    attributes_boardgamecategory,
    details_description,
    game_type
)
VALUES
    (1, 'Catan', 'Strategy', 'Basic resources trading game', 'Strategy'),
    (2, 'Carcassonne', 'Tile-laying', 'Build the French landscape', 'Tile-laying'),
    (3, 'Ticket to Ride', 'Train routes', 'Build tracks and connect cities', 'Train routes')
ON CONFLICT (board_game_id) DO NOTHING;


-- Insert inventory records (use nullable price_per_piece_per_day)
INSERT INTO inventory_records (
    record_id,
    price_per_piece_per_day,
    quantity,
    board_game_id
)
VALUES
    (1, 2.50, 10, 1),
    (2, 2.50, 0, 2),
    (3, 2.50, 5, 3)
ON CONFLICT (record_id) DO NOTHING;


-- statuses are inserted by Liquibase (changeSet id=3)

-- Insert addresses
INSERT INTO addresses (address_id, city, street, zip_code, street_number)
VALUES (1, 'Prague', 'Main', 11000, 1)
ON CONFLICT (address_id) DO NOTHING;

-- Insert users (keycloak_id/username used by service layer)
INSERT INTO users (user_id, keycloak_id, username, first_name, last_name, email, phone_number, address_id)
VALUES
    (1, 1, 'user1', 'User', 'One', 'user1@example.com', '123', 1),
    (2, 2, 'admin1', 'Admin', 'One', 'admin1@example.com', '123', 1)
ON CONFLICT (user_id) DO NOTHING;

-- Create one order for user1 with a valid status_id and return_date in the future.
-- status ids come from Liquibase insert order: created=1, paid=2, sent=3, delivered=4, cancelled=5, returned=6, overdue=7.
INSERT INTO orders (order_id, date, return_date, status_id, user_id)
VALUES
    (1, NOW(), NOW() + INTERVAL '1 day', 1, 1)
ON CONFLICT (order_id) DO NOTHING;

-- Create order lines (board_game_orders)
INSERT INTO board_game_orders (board_game_id, order_id, price_per_piece, quantity)
VALUES
    (1, 1, 2.50, 1)
ON CONFLICT (board_game_id, order_id) DO NOTHING;



