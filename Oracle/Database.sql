-- CSC371 | Phase 1 | Run once in an EMPTY project schema with F5.
-- Requires CREATE TABLE (with quota), SEQUENCE, TRIGGER and VIEW.
-- DDL commits automatically. No objects are dropped.
SET DEFINE OFF
PROMPT Creating people and address owners...

CREATE TABLE person (
 person_id NUMBER(10) PRIMARY KEY,
 first_name VARCHAR2(50) NOT NULL, last_name VARCHAR2(50) NOT NULL,
 email VARCHAR2(120) NOT NULL UNIQUE, date_of_birth DATE NOT NULL
);
CREATE TABLE person_phone (
 person_id NUMBER(10) REFERENCES person ON DELETE CASCADE,
 phone_no VARCHAR2(20),
 PRIMARY KEY(person_id,phone_no)
);
-- Category U: each owner references exactly one of three parent types.
CREATE TABLE customer (
 person_id NUMBER(10) PRIMARY KEY REFERENCES person,
 loyalty_points NUMBER(9) DEFAULT 0 NOT NULL CHECK(loyalty_points>=0),
 registered_on DATE DEFAULT SYSDATE NOT NULL
);
CREATE TABLE employee (
 person_id NUMBER(10) PRIMARY KEY REFERENCES person,
 hire_date DATE NOT NULL, salary NUMBER(12,2) NOT NULL CHECK(salary>0),
 job_type VARCHAR2(40) NOT NULL,
 supervisor_id NUMBER(10) REFERENCES employee,
 CHECK(supervisor_id<>person_id)
);
-- A shared primary key must be present in BOTH parent tables.
CREATE TABLE staff_customer (
 person_id NUMBER(10) PRIMARY KEY REFERENCES customer,
 staff_discount_pct NUMBER(5,2) NOT NULL CHECK(staff_discount_pct BETWEEN 0 AND 100),
 FOREIGN KEY(person_id) REFERENCES employee
);
CREATE TABLE supplier (
 supplier_id NUMBER(10) PRIMARY KEY, name VARCHAR2(90) NOT NULL,
 contact_email VARCHAR2(120) NOT NULL UNIQUE
);
CREATE TABLE warehouse (
 warehouse_id NUMBER(10) PRIMARY KEY, name VARCHAR2(90) NOT NULL,
 city VARCHAR2(60) NOT NULL
);
CREATE TABLE address_owner (
 owner_id NUMBER(10) PRIMARY KEY,
 customer_id NUMBER(10) UNIQUE REFERENCES customer,
 supplier_id NUMBER(10) UNIQUE REFERENCES supplier,
 warehouse_id NUMBER(10) UNIQUE REFERENCES warehouse,
 CHECK ((CASE WHEN customer_id IS NULL THEN 0 ELSE 1 END) +
        (CASE WHEN supplier_id IS NULL THEN 0 ELSE 1 END) +
        (CASE WHEN warehouse_id IS NULL THEN 0 ELSE 1 END) = 1)
);
CREATE TABLE address (
 address_id NUMBER(10) PRIMARY KEY,
 owner_id NUMBER(10) NOT NULL REFERENCES address_owner ON DELETE CASCADE,
 street VARCHAR2(150) NOT NULL, city VARCHAR2(60) NOT NULL,
 postal_code VARCHAR2(12) NOT NULL
);
CREATE TABLE category (
 category_id NUMBER(10) PRIMARY KEY, name VARCHAR2(80) NOT NULL UNIQUE,
 parent_category_id NUMBER(10) REFERENCES category,
 CHECK(parent_category_id<>category_id)
);
-- Exactly one subtype key, equal to the product ID. The two reverse
-- foreign keys are deferred so the subtype can follow its parent.
CREATE TABLE product (
 product_id NUMBER(10) PRIMARY KEY, name VARCHAR2(120) NOT NULL,
 description VARCHAR2(500), unit_price NUMBER(12,2) NOT NULL CHECK(unit_price>0),
 category_id NUMBER(10) NOT NULL REFERENCES category,
 supplier_id NUMBER(10) REFERENCES supplier,
 physical_id NUMBER(10) UNIQUE, digital_id NUMBER(10) UNIQUE,
 CHECK ((physical_id IS NOT NULL AND physical_id=product_id AND digital_id IS NULL)
     OR (digital_id IS NOT NULL AND digital_id=product_id AND physical_id IS NULL))
);
CREATE TABLE physical_product (
 product_id NUMBER(10) PRIMARY KEY REFERENCES product(physical_id),
 weight_kg NUMBER(9,3) NOT NULL CHECK(weight_kg>0), dimensions VARCHAR2(60) NOT NULL
);
CREATE TABLE digital_product (
 product_id NUMBER(10) PRIMARY KEY REFERENCES product(digital_id),
 download_url VARCHAR2(400) NOT NULL, file_size_mb NUMBER(12,2) NOT NULL CHECK(file_size_mb>0)
);
ALTER TABLE product ADD CONSTRAINT fk_physical_detail FOREIGN KEY(physical_id)
 REFERENCES physical_product(product_id) DEFERRABLE INITIALLY DEFERRED;
ALTER TABLE product ADD CONSTRAINT fk_digital_detail FOREIGN KEY(digital_id)
 REFERENCES digital_product(product_id) DEFERRABLE INITIALLY DEFERRED;

CREATE TABLE inventory (
 warehouse_id NUMBER(10) REFERENCES warehouse,
 product_id NUMBER(10) REFERENCES physical_product,
 qty_on_hand NUMBER(10) NOT NULL CHECK(qty_on_hand>=0),
 reorder_level NUMBER(10) NOT NULL CHECK(reorder_level>=0),
 PRIMARY KEY(warehouse_id,product_id)
);
CREATE TABLE orders (
 order_id NUMBER(10) PRIMARY KEY, customer_id NUMBER(10) NOT NULL REFERENCES customer,
 order_date DATE DEFAULT SYSDATE NOT NULL,
 status VARCHAR2(12) DEFAULT 'PENDING' NOT NULL CHECK(status IN ('PENDING','SHIPPED','DELIVERED')),
 first_line NUMBER(5) DEFAULT 1 NOT NULL CHECK(first_line=1)
);
CREATE TABLE order_item (
 order_id NUMBER(10) REFERENCES orders, line_no NUMBER(5) CHECK(line_no>0),
 product_id NUMBER(10) NOT NULL REFERENCES product,
 warehouse_id NUMBER(10), quantity NUMBER(8) NOT NULL CHECK(quantity>0),
 unit_price NUMBER(12,2) NOT NULL CHECK(unit_price>=0),
 PRIMARY KEY(order_id,line_no),
 FOREIGN KEY(warehouse_id,product_id) REFERENCES inventory
);
CREATE TABLE invoice (
 invoice_id NUMBER(10) PRIMARY KEY, order_id NUMBER(10) NOT NULL UNIQUE REFERENCES orders ON DELETE CASCADE,
 issued_on DATE NOT NULL, total_amount NUMBER(24,2) DEFAULT 0 NOT NULL CHECK(total_amount>=0)
);
-- Require line 1 and one invoice per order by COMMIT.
ALTER TABLE orders ADD CONSTRAINT fk_first_item FOREIGN KEY(order_id,first_line)
 REFERENCES order_item(order_id,line_no) DEFERRABLE INITIALLY DEFERRED;
ALTER TABLE orders ADD CONSTRAINT fk_order_invoice FOREIGN KEY(order_id)
 REFERENCES invoice(order_id) DEFERRABLE INITIALLY DEFERRED;
CREATE TABLE review (
 review_id NUMBER(10) PRIMARY KEY, customer_id NUMBER(10) NOT NULL REFERENCES customer,
 product_id NUMBER(10) NOT NULL REFERENCES product,
 rating NUMBER(1) NOT NULL CHECK(rating BETWEEN 1 AND 5),
 comments VARCHAR2(500), reviewed_on DATE DEFAULT SYSDATE NOT NULL,
 UNIQUE(customer_id,product_id)
);
-- Starts follow the explicit IDs in InsertData.sql. Invoice IDs are generated
-- by trg_new_invoice during the sample load, so invoice_seq begins at 1.
CREATE SEQUENCE person_seq START WITH 9 INCREMENT BY 1 NOCACHE NOCYCLE;
CREATE SEQUENCE supplier_seq START WITH 4 INCREMENT BY 1 NOCACHE NOCYCLE;
CREATE SEQUENCE warehouse_seq START WITH 3 INCREMENT BY 1 NOCACHE NOCYCLE;
CREATE SEQUENCE owner_seq START WITH 12 INCREMENT BY 1 NOCACHE NOCYCLE;
CREATE SEQUENCE address_seq START WITH 12 INCREMENT BY 1 NOCACHE NOCYCLE;
CREATE SEQUENCE category_seq START WITH 5 INCREMENT BY 1 NOCACHE NOCYCLE;
CREATE SEQUENCE product_seq START WITH 11 INCREMENT BY 1 NOCACHE NOCYCLE;
CREATE SEQUENCE order_seq START WITH 7 INCREMENT BY 1 NOCACHE NOCYCLE;
CREATE SEQUENCE invoice_seq START WITH 1 INCREMENT BY 1 NOCACHE NOCYCLE;
CREATE SEQUENCE review_seq START WITH 6 INCREMENT BY 1 NOCACHE NOCYCLE;

CREATE OR REPLACE TRIGGER trg_new_invoice
AFTER INSERT ON orders FOR EACH ROW
BEGIN
 INSERT INTO invoice(invoice_id,order_id,issued_on,total_amount)
 VALUES(invoice_seq.NEXTVAL,:NEW.order_id,:NEW.order_date,0);
END;
/
SHOW ERRORS

-- All lines store the final price paid after discounts. Do not double-deduct.
-- On an edit, reverse the old line before applying the replacement.
-- Oracle rolls back the entire statement if the replacement fails.
CREATE OR REPLACE TRIGGER trg_order_line
BEFORE INSERT OR UPDATE OR DELETE ON order_item FOR EACH ROW
DECLARE
 v_physical product.physical_id%TYPE;
BEGIN
 IF DELETING OR UPDATING THEN
   IF :OLD.warehouse_id IS NOT NULL THEN
     UPDATE inventory SET qty_on_hand=qty_on_hand+:OLD.quantity
     WHERE warehouse_id=:OLD.warehouse_id AND product_id=:OLD.product_id;
   END IF;
   UPDATE invoice SET total_amount=total_amount-:OLD.quantity*:OLD.unit_price
   WHERE order_id=:OLD.order_id;
 END IF;
 IF INSERTING OR UPDATING THEN
   SELECT physical_id INTO v_physical FROM product WHERE product_id=:NEW.product_id;
   IF v_physical IS NOT NULL THEN
     UPDATE inventory SET qty_on_hand=qty_on_hand-:NEW.quantity
     WHERE warehouse_id=:NEW.warehouse_id AND product_id=:NEW.product_id
       AND qty_on_hand>=:NEW.quantity;
     IF SQL%ROWCOUNT=0 THEN
       raise_application_error(-20001,'Insufficient stock or missing warehouse stock record');
     END IF;
   ELSIF :NEW.warehouse_id IS NOT NULL THEN
     raise_application_error(-20002,'Digital products need a NULL warehouse');
   END IF;
   UPDATE invoice SET total_amount=total_amount+:NEW.quantity*:NEW.unit_price
   WHERE order_id=:NEW.order_id;
   IF SQL%ROWCOUNT=0 THEN
     raise_application_error(-20003,'Create the order first');
   END IF;
 END IF;
END;
/
SHOW ERRORS

CREATE OR REPLACE VIEW vw_low_stock AS
 SELECT w.warehouse_id,w.name AS warehouse_name,p.product_id,p.name AS product_name,
        i.qty_on_hand,i.reorder_level
 FROM inventory i JOIN warehouse w ON w.warehouse_id=i.warehouse_id
 JOIN product p ON p.product_id=i.product_id
 WHERE i.qty_on_hand<=i.reorder_level;

PROMPT Check for invalid objects before loading data. Expect no rows.
SELECT object_name,object_type FROM user_objects WHERE status='INVALID';
