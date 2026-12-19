// Paste this entire block into Compass mongosh before importing any data.
(() => {
  const shop = db.getSiblingDB("ecommerce_lab");
  const schemas = {
    users: { bsonType: "object", required: ["person_id", "first_name", "last_name", "email", "date_of_birth", "phones", "roles"],
      properties: {
        person_id: {"bsonType": "number", "minimum": 1, "multipleOf": 1},
        first_name: {"bsonType": "string", "minLength": 1, "maxLength": 50},
        last_name: {"bsonType": "string", "minLength": 1, "maxLength": 50},
        email: {"bsonType": "string", "minLength": 1, "maxLength": 120},
        date_of_birth: {"bsonType": "string", "minLength": 1, "maxLength": 10, "pattern": "^\\d{4}-\\d{2}-\\d{2}$"},
        phones: {"bsonType": "array", "items": {"bsonType": "string", "minLength": 1, "maxLength": 20}, "minItems": 0, "uniqueItems": true},
        roles: {"bsonType": "array", "items": {"enum": ["customer", "employee"]}, "minItems": 1, "uniqueItems": true},
        customer: {"bsonType": "object", "required": ["loyalty_points", "registered_on"], "properties": {"loyalty_points": {"bsonType": "number", "minimum": 0, "multipleOf": 1}, "registered_on": {"bsonType": "string", "minLength": 1, "maxLength": 10, "pattern": "^\\d{4}-\\d{2}-\\d{2}$"}}},
        employee: {"bsonType": "object", "required": ["hire_date", "salary", "job_type"], "properties": {"hire_date": {"bsonType": "string", "minLength": 1, "maxLength": 10, "pattern": "^\\d{4}-\\d{2}-\\d{2}$"}, "salary": {"bsonType": "number", "minimum": 0.01}, "job_type": {"bsonType": "string", "minLength": 1, "maxLength": 40}, "supervisor_id": {"bsonType": "number", "minimum": 1, "multipleOf": 1}}},
        staff_discount_pct: {"bsonType": "number", "minimum": 0, "maximum": 100},
        addresses: {"bsonType": "array", "items": {"bsonType": "object", "required": ["street", "city", "postal_code"], "properties": {"street": {"bsonType": "string", "minLength": 1, "maxLength": 150}, "city": {"bsonType": "string", "minLength": 1, "maxLength": 60}, "postal_code": {"bsonType": "string", "minLength": 1, "maxLength": 12}}}, "minItems": 0},
      },
      oneOf: [{"properties": {"roles": {"enum": [["customer"]]}}, "required": ["customer"], "not": {"anyOf": [{"required": ["employee"]}, {"required": ["staff_discount_pct"]}]}}, {"properties": {"roles": {"enum": [["employee"]]}}, "required": ["employee"], "not": {"anyOf": [{"required": ["customer"]}, {"required": ["staff_discount_pct"]}]}}, {"properties": {"roles": {"minItems": 2}}, "required": ["customer", "employee", "staff_discount_pct"]}]
    },
    suppliers: { bsonType: "object", required: ["supplier_id", "name", "contact_email", "addresses"],
      properties: {
        supplier_id: {"bsonType": "number", "minimum": 1, "multipleOf": 1},
        name: {"bsonType": "string", "minLength": 1, "maxLength": 90},
        contact_email: {"bsonType": "string", "minLength": 1, "maxLength": 120},
        addresses: {"bsonType": "array", "items": {"bsonType": "object", "required": ["street", "city", "postal_code"], "properties": {"street": {"bsonType": "string", "minLength": 1, "maxLength": 150}, "city": {"bsonType": "string", "minLength": 1, "maxLength": 60}, "postal_code": {"bsonType": "string", "minLength": 1, "maxLength": 12}}}, "minItems": 0},
      }
    },
    warehouses: { bsonType: "object", required: ["warehouse_id", "name", "city", "addresses"],
      properties: {
        warehouse_id: {"bsonType": "number", "minimum": 1, "multipleOf": 1},
        name: {"bsonType": "string", "minLength": 1, "maxLength": 90},
        city: {"bsonType": "string", "minLength": 1, "maxLength": 60},
        addresses: {"bsonType": "array", "items": {"bsonType": "object", "required": ["street", "city", "postal_code"], "properties": {"street": {"bsonType": "string", "minLength": 1, "maxLength": 150}, "city": {"bsonType": "string", "minLength": 1, "maxLength": 60}, "postal_code": {"bsonType": "string", "minLength": 1, "maxLength": 12}}}, "minItems": 0},
      }
    },
    products: { bsonType: "object", required: ["product_id", "name", "unit_price", "category", "kind", "reviews"],
      properties: {
        product_id: {"bsonType": "number", "minimum": 1, "multipleOf": 1},
        name: {"bsonType": "string", "minLength": 1, "maxLength": 120},
        description: {"bsonType": "string", "minLength": 1, "maxLength": 500},
        unit_price: {"bsonType": "number", "minimum": 0.01},
        supplier_id: {"bsonType": "number", "minimum": 1, "multipleOf": 1},
        category: {"bsonType": "object", "required": ["category_id", "name"], "properties": {"category_id": {"bsonType": "number", "minimum": 1, "multipleOf": 1}, "name": {"bsonType": "string", "minLength": 1, "maxLength": 80}, "parent_category_id": {"bsonType": "number", "minimum": 1, "multipleOf": 1}}},
        kind: {"enum": ["physical", "digital"]},
        weight_kg: {"bsonType": "number", "minimum": 0.001},
        dimensions: {"bsonType": "string", "minLength": 1, "maxLength": 60},
        download_url: {"bsonType": "string", "minLength": 1, "maxLength": 400},
        file_size_mb: {"bsonType": "number", "minimum": 0.01},
        reviews: {"bsonType": "array", "items": {"bsonType": "object", "required": ["review_id", "customer_id", "rating", "reviewed_on"], "properties": {"review_id": {"bsonType": "number", "minimum": 1, "multipleOf": 1}, "customer_id": {"bsonType": "number", "minimum": 1, "multipleOf": 1}, "rating": {"bsonType": "number", "minimum": 1, "maximum": 5, "multipleOf": 1}, "comments": {"bsonType": "string", "minLength": 1, "maxLength": 500}, "reviewed_on": {"bsonType": "string", "minLength": 1, "maxLength": 10, "pattern": "^\\d{4}-\\d{2}-\\d{2}$"}}}, "minItems": 0},
      },
      oneOf: [{"properties": {"kind": {"enum": ["physical"]}}, "required": ["weight_kg", "dimensions"], "not": {"anyOf": [{"required": ["download_url"]}, {"required": ["file_size_mb"]}]}}, {"properties": {"kind": {"enum": ["digital"]}}, "required": ["download_url", "file_size_mb"], "not": {"anyOf": [{"required": ["weight_kg"]}, {"required": ["dimensions"]}]}}]
    },
    inventory: { bsonType: "object", required: ["warehouse_id", "product_id", "qty_on_hand", "reorder_level"],
      properties: {
        warehouse_id: {"bsonType": "number", "minimum": 1, "multipleOf": 1},
        product_id: {"bsonType": "number", "minimum": 1, "multipleOf": 1},
        qty_on_hand: {"bsonType": "number", "minimum": 0, "multipleOf": 1},
        reorder_level: {"bsonType": "number", "minimum": 0, "multipleOf": 1},
      }
    },
    orders: { bsonType: "object", required: ["order_id", "customer_id", "order_date", "status", "items", "invoice"],
      properties: {
        order_id: {"bsonType": "number", "minimum": 1, "multipleOf": 1},
        customer_id: {"bsonType": "number", "minimum": 1, "multipleOf": 1},
        order_date: {"bsonType": "string", "minLength": 1, "maxLength": 10, "pattern": "^\\d{4}-\\d{2}-\\d{2}$"},
        status: {"enum": ["PENDING", "SHIPPED", "DELIVERED"]},
        items: {"bsonType": "array", "items": {"bsonType": "object", "required": ["line_no", "product_id", "quantity", "unit_price"], "properties": {"line_no": {"bsonType": "number", "minimum": 1, "multipleOf": 1}, "product_id": {"bsonType": "number", "minimum": 1, "multipleOf": 1}, "warehouse_id": {"bsonType": "number", "minimum": 1, "multipleOf": 1}, "quantity": {"bsonType": "number", "minimum": 1, "multipleOf": 1}, "unit_price": {"bsonType": "number", "minimum": 0}}}, "minItems": 1},
        invoice: {"bsonType": "object", "required": ["invoice_id", "issued_on", "total_amount"], "properties": {"invoice_id": {"bsonType": "number", "minimum": 1, "multipleOf": 1}, "issued_on": {"bsonType": "string", "minLength": 1, "maxLength": 10, "pattern": "^\\d{4}-\\d{2}-\\d{2}$"}, "total_amount": {"bsonType": "number", "minimum": 0}}},
      }
    },
  };
  const existing = shop.getCollectionNames();
  for (const [name, schema] of Object.entries(schemas)) {
    if (existing.includes(name)) {
      print("Kept existing collection and validator: " + name);
      continue;
    }
    shop.createCollection(name, {validator: {$jsonSchema: schema}, validationAction: "error"});
  }
  shop.users.createIndex({"person_id": 1}, {unique:true});
  shop.users.createIndex({"email": 1}, {unique:true});
  shop.products.createIndex({"product_id": 1}, {unique:true});
  shop.suppliers.createIndex({"supplier_id": 1}, {unique:true});
  shop.suppliers.createIndex({"contact_email": 1}, {unique:true});
  shop.warehouses.createIndex({"warehouse_id": 1}, {unique:true});
  shop.orders.createIndex({"order_id": 1}, {unique:true});
  shop.orders.createIndex({"invoice.invoice_id": 1}, {unique:true});
  shop.inventory.createIndex({"warehouse_id": 1, "product_id": 1}, {unique:true});
  print("ecommerce_lab collections: " + shop.getCollectionNames().join(", "));
})();
