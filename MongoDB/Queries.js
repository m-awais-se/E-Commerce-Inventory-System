// Run each complete (() => { ... })(); block in the Compass shell.
// Check the initial import before editing data.
(() => {
  const shop = db.getSiblingDB("ecommerce_lab");
  const expected = {users:8, suppliers:3, warehouses:2, products:10, inventory:12, orders:6};
  for (const [name, count] of Object.entries(expected)) {
    const actual = shop.getCollection(name).countDocuments({});
    print(name + ": " + actual + (count === actual ? " OK" : " CHECK IMPORT, expected " + count));
  }
  print("Low stock (expect 3): " + shop.inventory.countDocuments({$expr:{$lte:["$qty_on_hand","$reorder_level"]}}));
})();

// Q1. What customer, product and quantity appear on each order line?
// Join orders, users and products. Expect 12 lines across all order statuses.
(() => {
  const shop = db.getSiblingDB("ecommerce_lab");
  const results = shop.orders.aggregate([
    {$lookup:{from:"users",localField:"customer_id",foreignField:"person_id",as:"buyer"}},
    {$unwind:"$buyer"},
    {$unwind:"$items"},
    {$lookup:{from:"products",localField:"items.product_id",foreignField:"product_id",as:"product"}},
    {$unwind:"$product"},
    {$sort:{order_id:1,"items.line_no":1}},
    {$project:{_id:0,order_id:1,line:"$items.line_no",
      customer:{$concat:["$buyer.first_name"," ","$buyer.last_name"]},
      product:"$product.name",quantity:"$items.quantity"}}
  ]).toArray();
  printjson(results);
})();

// Q2. Which five direct categories earned the most from delivered orders?
// Use the price paid, including staff discounts. Only four categories have sales.
(() => {
  const shop = db.getSiblingDB("ecommerce_lab");
  const results = shop.orders.aggregate([
    {$match:{status:"DELIVERED"}},
    {$unwind:"$items"},
    {$lookup:{from:"products",localField:"items.product_id",foreignField:"product_id",as:"product"}},
    {$unwind:"$product"},
    {$group:{_id:"$product.category.category_id",category:{$first:"$product.category.name"},
      revenue_pkr:{$sum:{$multiply:["$items.quantity","$items.unit_price"]}}}},
    {$sort:{revenue_pkr:-1,category:1}},
    {$limit:5},
    {$project:{_id:0,category:1,revenue_pkr:1}}
  ]).toArray();
  printjson(results);
})();
