import static com.mongodb.client.model.Filters.*;
import static com.mongodb.client.model.Updates.*;

import com.mongodb.client.*;
import java.util.*;
import org.bson.Document;
import org.bson.conversions.Bson;

class MongoDB extends Store {
  final MongoClient client;
  final MongoDatabase db;
  private static final String[] collections = {
    "products", "users", "orders", "inventory", "categories", "suppliers", "warehouses"
  };

  MongoDB(String uri) {
    this(uri, "ecommerce_lab");
  }

  MongoDB(String uri, String name) {
    require(!name.isBlank(), "Set mongodb.database in database.properties.");
    client = MongoClients.create(uri);
    try {
      db = client.getDatabase(name);
    } catch (RuntimeException e) {
      client.close();
      throw e;
    }
  }

  String name() {
    return "MongoDB";
  }

  public void close() {
    client.close();
  }

  MongoCollection<Document> col(int t) {
    return db.getCollection(collections[t]);
  }

  void load() {
    rows.clear();
    var names = db.listCollectionNames().into(new ArrayList<>());
    for (int t = 0; t < collections.length; t++) {
      if (t != CATEGORIES)
        require(
            names.contains(collections[t]),
            "Missing " + collections[t] + ". Run MongoDB/Setup.js and import the six files.");
      if (names.contains(collections[t]))
        rows.put(
            t,
            col(t).find().sort(new Document(ids[t], t == ORDERS ? -1 : 1)).into(new ArrayList<>()));
    }
    for (var p : list(PRODUCTS)) {
      var cat = sub(p, "category");
      if (find(CATEGORIES, num(cat, "category_id")) == null) list(CATEGORIES).add(copy(cat));
      for (var r : docs(p, "reviews"))
        list(REVIEWS).add(copy(r).append("product_id", p.get("product_id")));
    }
  }

  private int next(int t) {
    return list(t).stream().mapToInt(x -> num(x, ids[t])).max().orElse(0) + 1;
  }

  private void review(Document old, Document d) {
    int id = num(old == null ? d : old, "product_id");
    var p = find(PRODUCTS, id);
    var reviews = new ArrayList<>(docs(p, "reviews"));
    if (old != null) reviews.removeIf(r -> num(r, "review_id") == num(old, "review_id"));
    if (d != null) {
      Document review = copy(d);
      review.remove("product_id");
      reviews.add(review);
    }
    require(
        col(PRODUCTS)
                .updateOne(
                    and(eq("product_id", id), eq("reviews", p.get("reviews"))),
                    set("reviews", reviews))
                .getMatchedCount()
            == 1,
        "Reviews changed. Refresh and retry.");
  }

  // Imported categories live inside products. Only a category that must
  // exist independently needs the optional categories collection.
  private void category(Document old, Document d) {
    int id = num(d == null ? old : d, "category_id");
    if (d == null) {
      col(CATEGORIES).deleteOne(eq("_id", id));
      return;
    }
    require(
        list(CATEGORIES).stream()
            .noneMatch(
                c ->
                    num(c, "category_id") != id
                        && c.getString("name").equalsIgnoreCase(d.getString("name"))),
        "Category name already exists.");
    d.remove("_id");
    col(CATEGORIES)
        .replaceOne(eq("_id", id), d, new com.mongodb.client.model.ReplaceOptions().upsert(true));
    col(PRODUCTS).updateMany(eq("category.category_id", id), set("category", d));
  }

  // Standalone local MongoDB has no multi-document transactions. Use
  // conditional increments, then reverse successful changes on a failed save.
  private record Stock(int warehouse, int product) {
    Bson filter() {
      return and(eq("warehouse_id", warehouse), eq("product_id", product));
    }
  }

  private void order(Document old, Document d) {
    Map<Stock, Integer> delta = new LinkedHashMap<>(), applied = new LinkedHashMap<>();
    for (var o : new Document[] {old, d})
      if (o != null)
        for (var line : docs(o, "items")) {
          if (line.containsKey("warehouse_id")) {
            var key = new Stock(num(line, "warehouse_id"), num(line, "product_id"));
            delta.merge(key, (o == old ? 1 : -1) * num(line, "quantity"), Math::addExact);
          }
        }
    if (d != null) {
      int inv =
          old == null
              ? list(ORDERS).stream()
                      .mapToInt(x -> num(sub(x, "invoice"), "invoice_id"))
                      .max()
                      .orElse(999)
                  + 1
              : num(sub(old, "invoice"), "invoice_id");
      d.put(
          "invoice",
          new Document("invoice_id", inv)
              .append("issued_on", d.get("order_date"))
              .append("total_amount", total(d)));
    }
    try {
      for (var entry : delta.entrySet()) {
        int change = entry.getValue();
        if (change == 0) continue;
        Stock s = entry.getKey();
        var test = change < 0 ? and(s.filter(), gte("qty_on_hand", -change)) : s.filter();
        require(
            col(INVENTORY).updateOne(test, inc("qty_on_hand", change)).getMatchedCount() == 1,
            "Insufficient stock or missing inventory for "
                + label(PRODUCTS, s.product())
                + " in "
                + label(WAREHOUSES, s.warehouse()));
        applied.put(s, change);
      }
      persist(ORDERS, old, d);
    } catch (RuntimeException error) {
      for (var a : applied.entrySet())
        try {
          require(
              col(INVENTORY)
                      .updateOne(a.getKey().filter(), inc("qty_on_hand", -a.getValue()))
                      .getMatchedCount()
                  == 1,
              "Missing stock");
        } catch (Exception ex) {
          throw new IllegalStateException(
              "Restore failed. Check stock and order records before retrying.", error);
        }
      throw error;
    }
  }

  private void persist(int t, Document old, Document d) {
    if (old == null) {
      col(t).insertOne(d);
      return;
    }
    Bson test = eq("_id", old.get("_id"));
    if (t == ORDERS)
      test = and(test, eq("items", old.get("items")), eq("status", old.get("status")));
    long matched =
        d == null
            ? col(t).deleteOne(test).getDeletedCount()
            : col(t).replaceOne(test, d).getMatchedCount();
    require(matched == 1, "Record changed. Refresh and try again.");
  }

  void write(int t, Document old, Document d) {
    validate(t, old, d);
    if (old == null && t != INVENTORY) d.put(ids[t], next(t));
    switch (t) {
      case REVIEWS -> review(old, d);
      case CATEGORIES -> category(old, d);
      case ORDERS -> order(old, d);
      case PRODUCTS -> {
        // Preserve the old embedded category when its last product moves or is removed.
        if (old != null) {
          Document previous = copy(sub(old, "category"));
          int id = num(previous, "category_id");
          if ((d == null || num(sub(d, "category"), "category_id") != id)
              && list(PRODUCTS).stream()
                      .filter(x -> num(sub(x, "category"), "category_id") == id)
                      .count()
                  == 1)
            col(CATEGORIES)
                .replaceOne(
                    eq("_id", id),
                    previous,
                    new com.mongodb.client.model.ReplaceOptions().upsert(true));
        }
        persist(t, old, d);
      }
      default -> persist(t, old, d);
    }
  }
}
