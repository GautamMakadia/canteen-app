-- Users
INSERT INTO users (email, password, role) VALUES
('admin@canteen.com', '$2a$10$8UGiNs0BvdV0sa1VPrUX4OFjaKC610wILyJL5WBlM4ErC5lXO05Zm', 'CANTEEN_STAFF'),
('john.doe@example.com', '$2a$10$8UGiNs0BvdV0sa1VPrUX4OFjaKC610wILyJL5WBlM4ErC5lXO05Zm', 'CUSTOMER'),
('jane.smith@example.com', '$2a$10$8UGiNs0BvdV0sa1VPrUX4OFjaKC610wILyJL5WBlM4ErC5lXO05Zm', 'CUSTOMER'),
('admin2@canteen.com', '$2a$10$8UGiNs0BvdV0sa1VPrUX4OFjaKC610wILyJL5WBlM4ErC5lXO05Zm', 'CANTEEN_STAFF')
ON CONFLICT DO NOTHING;

-- Canteens
INSERT INTO canteen (name)
SELECT v.name
FROM (VALUES ('Main Campus Canteen'), ('Engineering Block Canteen')) AS v(name)
WHERE NOT EXISTS (SELECT 1 FROM canteen c WHERE c.name = v.name);

-- Canteen Staff (shared PK with users)
INSERT INTO canteen_staff (user_id, role, name, phone, canteen_id) VALUES
((SELECT id FROM users WHERE LOWER(email) = 'admin@canteen.com'), 'CANTEEN_STAFF', 'Super Admin', 9876543210, (SELECT id FROM canteen WHERE name = 'Main Campus Canteen')),
((SELECT id FROM users WHERE LOWER(email) = 'admin2@canteen.com'), 'CANTEEN_STAFF', 'Super2 Admin', 9876543211, (SELECT id FROM canteen WHERE name = 'Engineering Block Canteen'))
ON CONFLICT (user_id) DO NOTHING;

-- Customers (shared PK with users)
INSERT INTO customer (user_id, role, name, phone) VALUES
((SELECT id FROM users WHERE LOWER(email) = 'john.doe@example.com'), 'CUSTOMER', 'John Doe', 9123456780),
((SELECT id FROM users WHERE LOWER(email) = 'jane.smith@example.com'), 'CUSTOMER', 'Jane Smith', 9876501234)
ON CONFLICT (user_id) DO NOTHING;

-- Categories
INSERT INTO category (image_url, name, canteen_id) VALUES
('https://example.com/images/beverages.png', 'Beverages', (SELECT id FROM canteen WHERE name = 'Main Campus Canteen')),
('https://example.com/images/snacks.png', 'Snacks', (SELECT id FROM canteen WHERE name = 'Main Campus Canteen')),
('https://example.com/images/beverages.png', 'Beverages', (SELECT id FROM canteen WHERE name = 'Engineering Block Canteen')),
('https://example.com/images/snacks.png', 'Snacks', (SELECT id FROM canteen WHERE name = 'Engineering Block Canteen'))
ON CONFLICT (canteen_id, name) DO NOTHING;

-- Items (seed only if table is empty to keep restarts idempotent)
INSERT INTO item (image_url, is_available, name, price, canteen_id, category_id)
SELECT v.image_url, v.is_available, v.name, v.price, c.id, cat.id
FROM (VALUES
    ('https://example.com/images/coffee.png', TRUE, 'Coffee', 50.00, 'Main Campus Canteen', 'Beverages'),
    ('https://example.com/images/tea.png', TRUE, 'Tea', 30.00, 'Main Campus Canteen', 'Beverages'),
    ('https://example.com/images/samosa.png', TRUE, 'Samosa', 20.00, 'Main Campus Canteen', 'Snacks'),
    ('https://example.com/images/sandwich.png', TRUE, 'Sandwich', 40.00, 'Main Campus Canteen', 'Snacks'),
    ('https://example.com/images/espresso.png', TRUE, 'Espresso', 60.00, 'Engineering Block Canteen', 'Beverages'),
    ('https://example.com/images/juice.png', TRUE, 'Juice', 35.00, 'Engineering Block Canteen', 'Beverages'),
    ('https://example.com/images/pizza.png', TRUE, 'Pizza Slice', 70.00, 'Engineering Block Canteen', 'Snacks'),
    ('https://example.com/images/burger.png', TRUE, 'Veg Burger', 45.00, 'Engineering Block Canteen', 'Snacks')
) AS v(image_url, is_available, name, price, canteen_name, category_name)
JOIN canteen c ON c.name = v.canteen_name
JOIN category cat ON cat.name = v.category_name AND cat.canteen_id = c.id
WHERE NOT EXISTS (SELECT 1 FROM item);

-- Sub Item Types
INSERT INTO sub_item_type (extra_price, name, item_id) VALUES
(10.00, 'Extra Milk', (SELECT id FROM item WHERE name = 'Coffee')),
(5.00, 'Ginger', (SELECT id FROM item WHERE name = 'Tea')),
(8.00, 'Extra Sauce', (SELECT id FROM item WHERE name = 'Samosa')),
(7.00, 'Cheese', (SELECT id FROM item WHERE name = 'Sandwich'))
ON CONFLICT (item_id, name) DO NOTHING;

-- Orders (totals and item_count match order_item rows below)
INSERT INTO orders (created_at, updated_at, item_count, status, total, version, canteen_id, customer_id)
SELECT v.created_at, v.updated_at, v.item_count, v.status, v.total, 0, c.id, cu.user_id
FROM (VALUES
    (NOW() - INTERVAL '1 day', NOW() - INTERVAL '1 day', 3, 'CREATED', 148.00, 'Main Campus Canteen', 'John Doe'),
    (NOW() - INTERVAL '2 days', NOW() - INTERVAL '2 days', 4, 'PREPARING', 175.00, 'Engineering Block Canteen', 'Jane Smith'),
    (NOW() - INTERVAL '3 days', NOW() - INTERVAL '3 days', 1, 'PREPARING', 35.00, 'Main Campus Canteen', 'John Doe'),
    (NOW() - INTERVAL '4 days', NOW() - INTERVAL '4 days', 2, 'COMPLETED', 90.00, 'Engineering Block Canteen', 'Jane Smith')
) AS v(created_at, updated_at, item_count, status, total, canteen_name, customer_name)
JOIN canteen c ON c.name = v.canteen_name
JOIN customer cu ON cu.name = v.customer_name
WHERE NOT EXISTS (SELECT 1 FROM orders);

-- Order Items (include immutable price/name snapshots)
INSERT INTO order_item (quantity, item_name, unit_price, sub_item_name, sub_item_extra_price, line_total, item_id, order_id, sub_item_type_id)
SELECT v.quantity, v.item_name, v.unit_price, v.sub_item_name, v.sub_item_extra_price, v.line_total,
       i.id, o.id, s.id
FROM (VALUES
    (2, 'Coffee', 50.00, 'Extra Milk', 10.00, 120.00, 'John Doe', 'CREATED'),
    (1, 'Samosa', 20.00, 'Extra Sauce', 8.00, 28.00, 'John Doe', 'CREATED'),
    (3, 'Juice', 35.00, NULL, 0.00, 105.00, 'Jane Smith', 'PREPARING'),
    (1, 'Pizza Slice', 70.00, NULL, 0.00, 70.00, 'Jane Smith', 'PREPARING'),
    (1, 'Tea', 30.00, 'Ginger', 5.00, 35.00, 'John Doe', 'PREPARING'),
    (2, 'Veg Burger', 45.00, NULL, 0.00, 90.00, 'Jane Smith', 'COMPLETED')
) AS v(quantity, item_name, unit_price, sub_item_name, sub_item_extra_price, line_total, customer_name, order_status)
JOIN item i ON i.name = v.item_name
JOIN customer cu ON cu.name = v.customer_name
JOIN orders o ON o.customer_id = cu.user_id AND o.status = v.order_status
LEFT JOIN sub_item_type s ON s.name = v.sub_item_name AND s.item_id = i.id
WHERE NOT EXISTS (SELECT 1 FROM order_item);

-- Cart Items (each customer's cart contains items from a single canteen)
INSERT INTO cart_item (quantity, version, customer_id, item_id, sub_item_type_id) VALUES
(2, 0, (SELECT user_id FROM customer WHERE name = 'John Doe'), (SELECT id FROM item WHERE name = 'Coffee'), (SELECT id FROM sub_item_type WHERE name = 'Extra Milk')),
(1, 0, (SELECT user_id FROM customer WHERE name = 'John Doe'), (SELECT id FROM item WHERE name = 'Samosa'), (SELECT id FROM sub_item_type WHERE name = 'Extra Sauce')),
(2, 0, (SELECT user_id FROM customer WHERE name = 'John Doe'), (SELECT id FROM item WHERE name = 'Tea'), (SELECT id FROM sub_item_type WHERE name = 'Ginger')),
(1, 0, (SELECT user_id FROM customer WHERE name = 'John Doe'), (SELECT id FROM item WHERE name = 'Sandwich'), NULL),
(3, 0, (SELECT user_id FROM customer WHERE name = 'Jane Smith'), (SELECT id FROM item WHERE name = 'Juice'), NULL),
(1, 0, (SELECT user_id FROM customer WHERE name = 'Jane Smith'), (SELECT id FROM item WHERE name = 'Pizza Slice'), NULL),
(2, 0, (SELECT user_id FROM customer WHERE name = 'Jane Smith'), (SELECT id FROM item WHERE name = 'Espresso'), NULL),
(1, 0, (SELECT user_id FROM customer WHERE name = 'Jane Smith'), (SELECT id FROM item WHERE name = 'Veg Burger'), NULL)
ON CONFLICT ON CONSTRAINT uk_cart_item_unique_selection DO NOTHING;

-- Images
INSERT INTO image (image_url)
SELECT v.image_url
FROM (VALUES
    ('https://example.com/images/banner1.png'),
    ('https://example.com/images/banner2.png'),
    ('https://example.com/images/banner3.png')
) AS v(image_url)
WHERE NOT EXISTS (SELECT 1 FROM image);
