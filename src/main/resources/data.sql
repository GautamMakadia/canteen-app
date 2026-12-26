-- Users
INSERT INTO user (email, password, role) VALUES
('admin@canteen.com', '$2a$10$8UGiNs0BvdV0sa1VPrUX4OFjaKC610wILyJL5WBlM4ErC5lXO05Zm', 'ADMIN'),
('john.doe@example.com', '$2a$10$8UGiNs0BvdV0sa1VPrUX4OFjaKC610wILyJL5WBlM4ErC5lXO05Zm', 'CUSTOMER'),
('jane.smith@example.com', '$2a$10$8UGiNs0BvdV0sa1VPrUX4OFjaKC610wILyJL5WBlM4ErC5lXO05Zm', 'CUSTOMER'),
('admin2@canteen.com', '$2a$10$8UGiNs0BvdV0sa1VPrUX4OFjaKC610wILyJL5WBlM4ErC5lXO05Zm', 'ADMIN');


-- Admin (linked to user_id 1)
INSERT INTO canteen (name) VALUES
('Main Campus Canteen'),
('Engineering Block Canteen');

INSERT INTO admin (name, phone, user_id, canteen_id) VALUES
('Super Admin', 9876543210, (SELECT id FROM user WHERE email='admin@canteen.com'), (select id from canteen where canteen.name = 'Main Campus Canteen')),
('Super2 Admin', 9876543211, (SELECT id FROM user WHERE email='admin2@canteen.com'), (select id from canteen where canteen.name = 'Engineering Block Canteen'));

-- Customers (linked to user_id)
INSERT INTO customer (name, phone, user_id) VALUES
('John Doe', 9123456780, (SELECT id FROM user WHERE email='john.doe@example.com')),
('Jane Smith', 9876501234, (SELECT id FROM user WHERE email='jane.smith@example.com'));

-- Canteens


-- Categories
INSERT INTO category (image_url, name, canteen_id) VALUES
('https://example.com/images/beverages.png', 'Beverages', (SELECT id FROM canteen WHERE name='Main Campus Canteen')),
('https://example.com/images/snacks.png', 'Snacks', (SELECT id FROM canteen WHERE name='Main Campus Canteen')),
('https://example.com/images/beverages.png', 'Beverages', (SELECT id FROM canteen WHERE name='Engineering Block Canteen')),
('https://example.com/images/snacks.png', 'Snacks', (SELECT id FROM canteen WHERE name='Engineering Block Canteen'));

-- Items
INSERT INTO item (image_url, is_available, name, price, canteen_id, category_id) VALUES
('https://example.com/images/coffee.png', b'1', 'Coffee', 50.00, (SELECT id FROM canteen WHERE name='Main Campus Canteen'), (SELECT id FROM category WHERE name='Beverages' AND canteen_id=(SELECT id FROM canteen WHERE name='Main Campus Canteen'))),
('https://example.com/images/tea.png', b'1', 'Tea', 30.00, (SELECT id FROM canteen WHERE name='Main Campus Canteen'), (SELECT id FROM category WHERE name='Beverages' AND canteen_id=(SELECT id FROM canteen WHERE name='Main Campus Canteen'))),
('https://example.com/images/samosa.png', b'1', 'Samosa', 20.00, (SELECT id FROM canteen WHERE name='Main Campus Canteen'), (SELECT id FROM category WHERE name='Snacks' AND canteen_id=(SELECT id FROM canteen WHERE name='Main Campus Canteen'))),
('https://example.com/images/sandwich.png', b'1', 'Sandwich', 40.00, (SELECT id FROM canteen WHERE name='Main Campus Canteen'), (SELECT id FROM category WHERE name='Snacks' AND canteen_id=(SELECT id FROM canteen WHERE name='Main Campus Canteen'))),
('https://example.com/images/espresso.png', b'1', 'Espresso', 60.00, (SELECT id FROM canteen WHERE name='Engineering Block Canteen'), (SELECT id FROM category WHERE name='Beverages' AND canteen_id=(SELECT id FROM canteen WHERE name='Engineering Block Canteen'))),
('https://example.com/images/juice.png', b'1', 'Juice', 35.00, (SELECT id FROM canteen WHERE name='Engineering Block Canteen'), (SELECT id FROM category WHERE name='Beverages' AND canteen_id=(SELECT id FROM canteen WHERE name='Engineering Block Canteen'))),
('https://example.com/images/pizza.png', b'1', 'Pizza Slice', 70.00, (SELECT id FROM canteen WHERE name='Engineering Block Canteen'), (SELECT id FROM category WHERE name='Snacks' AND canteen_id=(SELECT id FROM canteen WHERE name='Engineering Block Canteen'))),
('https://example.com/images/burger.png', b'1', 'Veg Burger', 45.00, (SELECT id FROM canteen WHERE name='Engineering Block Canteen'), (SELECT id FROM category WHERE name='Snacks' AND canteen_id=(SELECT id FROM canteen WHERE name='Engineering Block Canteen')));

-- Sub Item Types
INSERT INTO sub_item_type (extra_price, name, item_id) VALUES
(10.00, 'Extra Milk', (SELECT id FROM item WHERE name='Coffee')),
(5.00, 'Ginger', (SELECT id FROM item WHERE name='Tea')),
(8.00, 'Extra Sauce', (SELECT id FROM item WHERE name='Samosa')),
(7.00, 'Cheese', (SELECT id FROM item WHERE name='Sandwich'));

-- Orders (totals and item_count match order_item rows below)
INSERT INTO orders (created_at, updated_at, item_count, status, total, version, canteen_id, customer_id) VALUES
(DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), 3, 'CREATED', 148.00, 0, (SELECT id FROM canteen WHERE name='Main Campus Canteen'), (SELECT id FROM customer WHERE name='John Doe')),
(DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), 4, 'PREPARING', 175.00, 0, (SELECT id FROM canteen WHERE name='Engineering Block Canteen'), (SELECT id FROM customer WHERE name='Jane Smith')),
(DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY), 1, 'PREPARING', 35.00, 0, (SELECT id FROM canteen WHERE name='Main Campus Canteen'), (SELECT id FROM customer WHERE name='John Doe')),
(DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY), 2, 'COMPLETED', 90.00, 0, (SELECT id FROM canteen WHERE name='Engineering Block Canteen'), (SELECT id FROM customer WHERE name='Jane Smith'));

-- Order Items (include immutable price/name snapshots)
INSERT INTO order_item (quantity, item_name, unit_price, sub_item_name, sub_item_extra_price, line_total, item_id, order_id, sub_item_type_id) VALUES
(2, 'Coffee', 50.00, 'Extra Milk', 10.00, 120.00, (SELECT id FROM item WHERE name='Coffee'), (SELECT id FROM orders WHERE customer_id=(SELECT id FROM customer WHERE name='John Doe') AND status='CREATED'), (SELECT id FROM sub_item_type WHERE name='Extra Milk')),
(1, 'Samosa', 20.00, 'Extra Sauce', 8.00, 28.00, (SELECT id FROM item WHERE name='Samosa'), (SELECT id FROM orders WHERE customer_id=(SELECT id FROM customer WHERE name='John Doe') AND status='CREATED'), (SELECT id FROM sub_item_type WHERE name='Extra Sauce')),
(3, 'Juice', 35.00, NULL, 0.00, 105.00, (SELECT id FROM item WHERE name='Juice'), (SELECT id FROM orders WHERE customer_id=(SELECT id FROM customer WHERE name='Jane Smith') AND status='PREPARING'), NULL),
(1, 'Pizza Slice', 70.00, NULL, 0.00, 70.00, (SELECT id FROM item WHERE name='Pizza Slice'), (SELECT id FROM orders WHERE customer_id=(SELECT id FROM customer WHERE name='Jane Smith') AND status='PREPARING'), NULL),
(1, 'Tea', 30.00, 'Ginger', 5.00, 35.00, (SELECT id FROM item WHERE name='Tea'), (SELECT id FROM orders WHERE customer_id=(SELECT id FROM customer WHERE name='John Doe') AND status='PREPARING'), (SELECT id FROM sub_item_type WHERE name='Ginger')),
(2, 'Veg Burger', 45.00, NULL, 0.00, 90.00, (SELECT id FROM item WHERE name='Veg Burger'), (SELECT id FROM orders WHERE customer_id=(SELECT id FROM customer WHERE name='Jane Smith') AND status='COMPLETED'), NULL);

-- Cart Items (each customer's cart contains items from a single canteen)
INSERT INTO cart_item (quantity, version, customer_id, item_id, sub_item_type_id) VALUES
(2, 0, (SELECT id FROM customer WHERE name='John Doe'), (SELECT id FROM item WHERE name='Coffee'), (SELECT id FROM sub_item_type WHERE name='Extra Milk')),
(1, 0, (SELECT id FROM customer WHERE name='John Doe'), (SELECT id FROM item WHERE name='Samosa'), (SELECT id FROM sub_item_type WHERE name='Extra Sauce')),
(2, 0, (SELECT id FROM customer WHERE name='John Doe'), (SELECT id FROM item WHERE name='Tea'), (SELECT id FROM sub_item_type WHERE name='Ginger')),
(1, 0, (SELECT id FROM customer WHERE name='John Doe'), (SELECT id FROM item WHERE name='Sandwich'), NULL),
(3, 0, (SELECT id FROM customer WHERE name='Jane Smith'), (SELECT id FROM item WHERE name='Juice'), NULL),
(1, 0, (SELECT id FROM customer WHERE name='Jane Smith'), (SELECT id FROM item WHERE name='Pizza Slice'), NULL),
(2, 0, (SELECT id FROM customer WHERE name='Jane Smith'), (SELECT id FROM item WHERE name='Espresso'), NULL),
(1, 0, (SELECT id FROM customer WHERE name='Jane Smith'), (SELECT id FROM item WHERE name='Veg Burger'), NULL);

-- Images
INSERT INTO image (image_url) VALUES
('https://example.com/images/banner1.png'),
('https://example.com/images/banner2.png'),
('https://example.com/images/banner3.png');
