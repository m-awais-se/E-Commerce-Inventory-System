# Stockroom

Manage products, place orders and track stock across warehouses in one JavaFX desktop app. Choose **Oracle** or **MongoDB** at startup. Both use the same screens and start with the same sample data, but each saves changes independently.

[Run locally](#getting-started) · [Compare the databases](#one-checkout-two-databases) · [Read the project report (PDF)](Documentation/Stockroom_Final_Report.pdf)

## Features

- **Dashboard** — View recent orders, low-stock alerts and delivered revenue by category.
- **Product catalogue** — Add, search, edit and delete physical and digital products.
- **Inventory** — Track quantities by warehouse, set reorder levels and filter low-stock items.
- **Customers and employees** — Manage contact details, loyalty points, supervisors and staff discounts.
- **Orders** — Combine physical and digital items in one order and track it from pending to delivered.
- **Stock control** — Check availability, deduct stock on purchase and restore it when an order is deleted.
- **Invoices** — Apply staff discounts automatically and preserve purchase prices when catalogue prices change.
- **Reviews** — Manage ratings and comments with one review per customer per product.
- **Categories and suppliers** — Organize products into subcategories and assign suppliers.
- **Database switching** — Switch between Oracle and MongoDB without restarting the app.

## Screenshots

### Dashboard

![Stockroom dashboard showing delivered revenue, low stock by warehouse and recent orders](Documentation/screenshots/Dashboard.png)

### Products

![Products screen with search, product types, prices, suppliers and record controls](Documentation/screenshots/Products.png)

## One checkout, two databases

| | [Oracle](Oracle/) | [MongoDB](MongoDB/) |
| --- | --- | --- |
| Order details | Related rows in `ORDERS` and `ORDER_ITEM` | An `items` array in each order document |
| Invoice | Triggers create the invoice and update its total. | Java calculates the total and embeds the invoice in the order. |
| Inventory | A trigger deducts stock within the order transaction. | Java uses conditional updates and restores earlier deductions if a later item fails. |
| Sales reports | [SQL joins and grouping](Oracle/Queries.sql) | [Aggregation pipelines](MongoDB/Queries.js) |


## Getting started

Use **JDK 25** and Maven. IntelliJ IDEA’s bundled Maven works. The first run downloads JavaFX and the database drivers.

Choose one database below. If the sample data is already loaded, [run Stockroom](#run-stockroom) directly.

<details>
<summary><strong>Set up MongoDB</strong></summary>

1. Start MongoDB Server and connect in Compass using `mongodb://127.0.0.1:27017`.
2. Run [Setup.js](MongoDB/Setup.js) in the Compass shell. Refresh the sidebar and expand `ecommerce_lab`.
3. In each collection, choose **Add Data → Import JSON or CSV file**. Import the matching file from `MongoDB/` once for each of `users`, `suppliers`, `warehouses`, `products`, `inventory` and `orders`.
4. Run [Queries.js](MongoDB/Queries.js) in the shell to check document counts and query results.

`constraints.json` documents the validation rules. Skip it during import. The default local MongoDB connection works without a properties file.

</details>

<details>
<summary><strong>Set up Oracle</strong></summary>

1. In SQL Developer, connect to the `XEPDB1` service on `localhost:1521`. For a fresh installation, use an administrator account in that pluggable database to create the project user. Replace the password placeholder locally.

   ```sql
   CREATE USER ecommerce IDENTIFIED BY "YOUR_PRIVATE_PASSWORD";
   GRANT CREATE SESSION, CREATE TABLE, CREATE SEQUENCE, CREATE TRIGGER, CREATE VIEW TO ecommerce;
   ALTER USER ecommerce QUOTA 100M ON USERS;
   ```

2. Connect as `ecommerce` to the same service. With auto-commit disabled, run [Database.sql](Oracle/Database.sql), [InsertData.sql](Oracle/InsertData.sql) and [Queries.sql](Oracle/Queries.sql) in that order using **F5**. Start with an empty schema and check each script for errors.
3. Copy [database.properties.example](Application/database.properties.example) to `Application/database.properties`. Enter your project password in `oracle.password` or set the `ORACLE_PASSWORD` environment variable. The environment variable takes precedence.

Keep `database.properties` out of Git. Commit only the example with the password blank.

</details>

## Run Stockroom

In IntelliJ IDEA, open the repository, link [Application/pom.xml](Application/pom.xml) as a Maven project and select JDK 25 for both the project and Maven runner. Open **Maven → Plugins → javafx → javafx:run**.

Alternatively, with Maven on your PATH, run this from the repository root.

```shell
mvn -f Application/pom.xml javafx:run
```

Select **Oracle** or **MongoDB** on the startup screen.
