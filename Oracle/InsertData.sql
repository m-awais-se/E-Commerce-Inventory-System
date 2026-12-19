-- Run ONCE after Database.sql, using F5 with autocommit OFF.
-- One transaction. On an error, roll back the whole sample load.
SET DEFINE OFF
DECLARE
  n NUMBER;
BEGIN
INSERT INTO person VALUES (1, 'Ali', 'Khan', 'ali@example.com', DATE '1991-01-12');
INSERT INTO person_phone VALUES (1, '03001234561');
INSERT INTO customer VALUES (1, 50, DATE '2025-01-01');
INSERT INTO person VALUES (2, 'Sara', 'Malik', 'sara@example.com', DATE '1992-02-12');
INSERT INTO person_phone VALUES (2, '03001234562');
INSERT INTO customer VALUES (2, 100, DATE '2025-01-02');
INSERT INTO person VALUES (3, 'Zain', 'Tariq', 'zain@example.com', DATE '1993-03-12');
INSERT INTO person_phone VALUES (3, '03001234563');
INSERT INTO customer VALUES (3, 150, DATE '2025-01-03');
INSERT INTO person VALUES (4, 'Hina', 'Noor', 'hina@example.com', DATE '1994-04-12');
INSERT INTO person_phone VALUES (4, '03001234564');
INSERT INTO customer VALUES (4, 200, DATE '2025-01-04');
INSERT INTO person VALUES (5, 'Bilal', 'Shah', 'bilal@example.com', DATE '1995-05-12');
INSERT INTO person_phone VALUES (5, '03001234565');
INSERT INTO customer VALUES (5, 250, DATE '2025-01-05');
INSERT INTO person VALUES (6, 'Ayesha', 'Raza', 'ayesha@example.com', DATE '1996-06-12');
INSERT INTO person_phone VALUES (6, '03001234566');
INSERT INTO customer VALUES (6, 300, DATE '2025-01-06');
INSERT INTO person VALUES (7, 'Usman', 'Ali', 'usman@example.com', DATE '1997-07-12');
INSERT INTO person_phone VALUES (7, '03001234567');
INSERT INTO person VALUES (8, 'Maha', 'Ahmed', 'maha@example.com', DATE '1998-08-12');
INSERT INTO person_phone VALUES (8, '03001234568');
INSERT INTO person_phone VALUES (1, '03339876543');
INSERT INTO employee VALUES (7, DATE '2024-07-01', 120000, 'Manager', NULL);
INSERT INTO employee VALUES (8, DATE '2024-08-01', 65000, 'Warehouse staff', 7);
INSERT INTO employee VALUES (1, DATE '2024-01-01', 65000, 'Sales executive', 7);
INSERT INTO staff_customer VALUES (1, 10);
INSERT INTO supplier VALUES (1, 'Capital Tech', 'sales1@example.com');
INSERT INTO supplier VALUES (2, 'Indus Books', 'sales2@example.com');
INSERT INTO supplier VALUES (3, 'Pak Office', 'sales3@example.com');
INSERT INTO warehouse VALUES (1, 'Islamabad Depot', 'Islamabad');
INSERT INTO warehouse VALUES (2, 'Lahore Depot', 'Lahore');
INSERT INTO address_owner VALUES (1, 1, NULL, NULL);
INSERT INTO address VALUES (1, 1, 'Unit 1, Main Road', 'Lahore', '54000');
INSERT INTO address_owner VALUES (2, 2, NULL, NULL);
INSERT INTO address VALUES (2, 2, 'Unit 2, Main Road', 'Islamabad', '44000');
INSERT INTO address_owner VALUES (3, 3, NULL, NULL);
INSERT INTO address VALUES (3, 3, 'Unit 3, Main Road', 'Lahore', '54000');
INSERT INTO address_owner VALUES (4, 4, NULL, NULL);
INSERT INTO address VALUES (4, 4, 'Unit 4, Main Road', 'Islamabad', '44000');
INSERT INTO address_owner VALUES (5, 5, NULL, NULL);
INSERT INTO address VALUES (5, 5, 'Unit 5, Main Road', 'Lahore', '54000');
INSERT INTO address_owner VALUES (6, 6, NULL, NULL);
INSERT INTO address VALUES (6, 6, 'Unit 6, Main Road', 'Islamabad', '44000');
INSERT INTO address_owner VALUES (7, NULL, 1, NULL);
INSERT INTO address VALUES (7, 7, 'Unit 7, Main Road', 'Lahore', '54000');
INSERT INTO address_owner VALUES (8, NULL, 2, NULL);
INSERT INTO address VALUES (8, 8, 'Unit 8, Main Road', 'Islamabad', '44000');
INSERT INTO address_owner VALUES (9, NULL, 3, NULL);
INSERT INTO address VALUES (9, 9, 'Unit 9, Main Road', 'Lahore', '54000');
INSERT INTO address_owner VALUES (10, NULL, NULL, 1);
INSERT INTO address VALUES (10, 10, 'Unit 10, Main Road', 'Islamabad', '44000');
INSERT INTO address_owner VALUES (11, NULL, NULL, 2);
INSERT INTO address VALUES (11, 11, 'Unit 11, Main Road', 'Lahore', '54000');
INSERT INTO category VALUES (1, 'Electronics', NULL);
INSERT INTO category VALUES (2, 'Accessories', 1);
INSERT INTO category VALUES (3, 'Books', NULL);
INSERT INTO category VALUES (4, 'Office', NULL);
INSERT INTO product VALUES (1, 'Dell Laptop', 'Dell Laptop - retail', 150000, 1, 1, 1, NULL);
INSERT INTO physical_product VALUES (1, 1.8, '35x24x2 cm');
INSERT INTO product VALUES (2, 'Wireless Mouse', 'Wireless Mouse - retail', 2500, 2, 1, 2, NULL);
INSERT INTO physical_product VALUES (2, 0.1, '10x6x4 cm');
INSERT INTO product VALUES (3, 'Keyboard', 'Keyboard - retail', 5000, 2, 1, 3, NULL);
INSERT INTO physical_product VALUES (3, 0.6, '44x14x3 cm');
INSERT INTO product VALUES (4, 'Monitor', 'Monitor - retail', 55000, 1, 1, 4, NULL);
INSERT INTO physical_product VALUES (4, 4, '60x45x18 cm');
INSERT INTO product VALUES (5, 'Desk Lamp', 'Desk Lamp - retail', 4000, 4, 3, 5, NULL);
INSERT INTO physical_product VALUES (5, 0.8, '15x15x40 cm');
INSERT INTO product VALUES (6, 'Notebook', 'Notebook - retail', 500, 4, 3, 6, NULL);
INSERT INTO physical_product VALUES (6, 0.2, '21x15x1 cm');
INSERT INTO product VALUES (7, 'USB Hub', 'USB Hub - retail', 3000, 2, NULL, 7, NULL);
INSERT INTO physical_product VALUES (7, 0.09, '9x3x1 cm');
INSERT INTO product VALUES (8, 'Java E-Book', 'Java E-Book - retail', 1500, 3, 2, NULL, 8);
INSERT INTO digital_product VALUES (8, 'https://example.com/books/8.pdf', 16);
INSERT INTO product VALUES (9, 'SQL E-Book', 'SQL E-Book - retail', 2000, 3, 2, NULL, 9);
INSERT INTO digital_product VALUES (9, 'https://example.com/books/9.pdf', 18);
INSERT INTO product VALUES (10, 'Design E-Book', 'Design E-Book - retail', 1800, 3, NULL, NULL, 10);
INSERT INTO digital_product VALUES (10, 'https://example.com/books/10.pdf', 20);

-- Opening balances BEFORE orders. Triggers apply stock and invoice changes.
INSERT INTO inventory VALUES (1, 1, 3, 2);
INSERT INTO inventory VALUES (1, 2, 10, 2);
INSERT INTO inventory VALUES (1, 3, 8, 2);
INSERT INTO inventory VALUES (1, 4, 6, 2);
INSERT INTO inventory VALUES (1, 5, 12, 2);
INSERT INTO inventory VALUES (1, 6, 20, 2);
INSERT INTO inventory VALUES (1, 7, 1, 2);
INSERT INTO inventory VALUES (2, 1, 6, 2);
INSERT INTO inventory VALUES (2, 2, 8, 2);
INSERT INTO inventory VALUES (2, 3, 9, 2);
INSERT INTO inventory VALUES (2, 4, 3, 2);
INSERT INTO inventory VALUES (2, 5, 7, 2);
-- Customer 1 pays 90% of list price. Digital lines have no warehouse.
INSERT INTO orders VALUES (1, 1, DATE '2026-11-01', 'DELIVERED', 1);
INSERT INTO order_item VALUES (1, 1, 1, 1, 1, 135000);
INSERT INTO order_item VALUES (1, 2, 2, 1, 2, 2250);
INSERT INTO orders VALUES (2, 2, DATE '2026-11-02', 'DELIVERED', 1);
INSERT INTO order_item VALUES (2, 1, 4, 2, 1, 55000);
INSERT INTO order_item VALUES (2, 2, 8, NULL, 1, 1500);
INSERT INTO orders VALUES (3, 3, DATE '2026-11-03', 'DELIVERED', 1);
INSERT INTO order_item VALUES (3, 1, 3, 1, 2, 5000);
INSERT INTO order_item VALUES (3, 2, 9, NULL, 1, 2000);
INSERT INTO orders VALUES (4, 4, DATE '2026-11-04', 'DELIVERED', 1);
INSERT INTO order_item VALUES (4, 1, 1, 2, 1, 150000);
INSERT INTO order_item VALUES (4, 2, 5, 2, 1, 4000);
INSERT INTO orders VALUES (5, 5, DATE '2026-11-05', 'SHIPPED', 1);
INSERT INTO order_item VALUES (5, 1, 6, 1, 4, 500);
INSERT INTO order_item VALUES (5, 2, 2, 2, 1, 2500);
INSERT INTO orders VALUES (6, 2, DATE '2026-11-06', 'PENDING', 1);
INSERT INTO order_item VALUES (6, 1, 3, 2, 1, 5000);
INSERT INTO order_item VALUES (6, 2, 8, NULL, 1, 1500);
INSERT INTO review VALUES (1, 1, 1, 5, 'Fast laptop', DATE '2026-11-20');
INSERT INTO review VALUES (2, 1, 2, 4, 'Comfortable grip', DATE '2026-11-20');
INSERT INTO review VALUES (3, 2, 4, 5, 'Sharp display', DATE '2026-11-20');
INSERT INTO review VALUES (4, 2, 8, 4, 'Useful examples', DATE '2026-11-20');
INSERT INTO review VALUES (5, 3, 9, 5, 'Clear SQL lessons', DATE '2026-11-20');
SELECT COUNT(*) INTO n FROM invoice;
IF n<>6 THEN raise_application_error(-20010,'Expected 6 invoices'); END IF;
SELECT COUNT(*) INTO n FROM invoice v
 WHERE v.total_amount<>(SELECT SUM(i.quantity*i.unit_price) FROM order_item i WHERE i.order_id=v.order_id);
IF n<>0 THEN raise_application_error(-20011,'Invoice totals do not match'); END IF;
SELECT COUNT(*) INTO n FROM vw_low_stock;
IF n<>3 THEN raise_application_error(-20012,'Expected 3 low stock rows'); END IF;
COMMIT;
EXCEPTION WHEN OTHERS THEN
 ROLLBACK;
 RAISE;
END;
/

PROMPT Expected counts: 10 products, 6 orders, 12 lines, 6 invoices, 3 low-stock records.
SELECT (SELECT COUNT(*) FROM product) AS products,
       (SELECT COUNT(*) FROM orders) AS orders_count,
       (SELECT COUNT(*) FROM order_item) AS lines_count,
       (SELECT COUNT(*) FROM invoice) AS invoices,
       (SELECT COUNT(*) FROM vw_low_stock) AS low_stock FROM dual;
PROMPT Expected invoice totals in order: 139500, 56500, 12000, 154000, 4500, 6500.
SELECT order_id,total_amount FROM invoice ORDER BY order_id;
SELECT * FROM vw_low_stock ORDER BY warehouse_id,product_id;

PROMPT Before the first new entry, expect PERSON_SEQ 9 and PRODUCT_SEQ 11.
-- Reading metadata here does not consume an ID. These sequences use NOCACHE.
SELECT sequence_name, last_number AS next_id
FROM user_sequences
WHERE sequence_name IN ('PERSON_SEQ','PRODUCT_SEQ','ORDER_SEQ','INVOICE_SEQ')
ORDER BY sequence_name;
