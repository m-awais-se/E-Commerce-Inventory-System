-- CSC371 Part Ib | Run after InsertData.sql. All amounts in PKR.
-- Q1. Which products did each customer buy in delivered orders, and how much did each line cost?
-- Four-table join. Expect 8 lines.
SELECT o.order_id, p.first_name || ' ' || p.last_name AS customer_name,
       pr.name AS product_name, i.quantity, i.unit_price,
       i.quantity*i.unit_price AS line_total
FROM person p
JOIN orders o ON o.customer_id=p.person_id
JOIN order_item i ON i.order_id=o.order_id
JOIN product pr ON pr.product_id=i.product_id
WHERE o.status='DELIVERED'
ORDER BY o.order_id,i.line_no;

-- Q2. Which direct categories earned over Rs 50,000 from delivered orders,
-- and how many distinct orders contributed to each?
-- Expected: Electronics, 3 orders, 340000. Count each order once per category.
SELECT c.name AS category_name, COUNT(DISTINCT o.order_id) AS order_count,
       SUM(i.quantity*i.unit_price) AS revenue
FROM category c
JOIN product p ON p.category_id=c.category_id
JOIN order_item i ON i.product_id=p.product_id
JOIN orders o ON o.order_id=i.order_id
WHERE o.status='DELIVERED'
GROUP BY c.category_id,c.name
HAVING SUM(i.quantity*i.unit_price)>50000
ORDER BY revenue DESC,c.name;

-- Q3. Which products have never appeared in any order?
-- Expected: USB Hub and Design E-Book.
SELECT p.product_id,p.name
FROM product p
WHERE NOT EXISTS (SELECT 1 FROM order_item i WHERE i.product_id=p.product_id)
ORDER BY p.product_id;

-- Q4. Which customers have both placed an order and submitted a review?
-- INTERSECT uses IDs so people with the same name remain distinct.
-- Expected: Ali Khan, Sara Malik and Zain Tariq.
SELECT p.person_id,p.first_name,p.last_name
FROM person p
JOIN (SELECT customer_id FROM orders
      INTERSECT
      SELECT customer_id FROM review) both_sets
ON both_sets.customer_id=p.person_id
ORDER BY p.person_id;
