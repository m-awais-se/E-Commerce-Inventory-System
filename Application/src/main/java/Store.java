import java.math.BigDecimal;
import java.util.*;
import org.bson.Document;

// One shared record shape for both databases. Editors operate on copies.
abstract class Store implements AutoCloseable {
  static final String[] sections = {
    "Products", "People", "Orders", "Inventory", "Categories", "Suppliers", "Warehouses", "Reviews"
  };
  static final String[] ids = {
    "product_id",
    "person_id",
    "order_id",
    "warehouse_id",
    "category_id",
    "supplier_id",
    "warehouse_id",
    "review_id"
  };
  static final int PRODUCTS = 0,
      PEOPLE = 1,
      ORDERS = 2,
      INVENTORY = 3,
      CATEGORIES = 4,
      SUPPLIERS = 5,
      WAREHOUSES = 6,
      REVIEWS = 7;
  final Map<Integer, List<Document>> rows = new HashMap<>();

  abstract void load() throws Exception;

  abstract void write(int section, Document before, Document after) throws Exception;

  abstract String name();

  public abstract void close();

  List<Document> list(int t) {
    return rows.computeIfAbsent(t, k -> new ArrayList<>());
  }

  static int num(Document d, String k) {
    return ((Number) d.getOrDefault(k, 0)).intValue();
  }

  static double dec(Document d, String k) {
    return ((Number) d.getOrDefault(k, 0)).doubleValue();
  }

  static List<Document> docs(Document d, String k) {
    return d.getList(k, Document.class, List.of());
  }

  static Document sub(Document d, String k) {
    return d.get(k, Document.class);
  }

  static Document copy(Document d) {
    return d == null ? new Document() : Document.parse(d.toJson());
  }

  static String money(double n) {
    return String.format(Locale.US, "%,.2f", n);
  }

  static double total(Document order) {
    return docs(order, "items").stream()
        .map(
            i ->
                BigDecimal.valueOf(dec(i, "unit_price"))
                    .multiply(BigDecimal.valueOf(num(i, "quantity"))))
        .reduce(BigDecimal.ZERO, BigDecimal::add)
        .doubleValue();
  }

  Document find(int t, int key) {
    return list(t).stream().filter(x -> num(x, ids[t]) == key).findFirst().orElse(null);
  }

  String label(int t, int key) {
    Document d = find(t, key);
    if (d == null) return key == 0 ? "—" : "#" + key;
    return t == PEOPLE ? d.get("first_name") + " " + d.get("last_name") : d.getString("name");
  }

  static boolean low(Document d) {
    return num(d, "qty_on_hand") <= num(d, "reorder_level");
  }

  static void require(boolean ok, String message) {
    if (!ok) throw new IllegalArgumentException(message);
  }

  static String stockKey(Document d) {
    return num(d, "warehouse_id") + "/" + num(d, "product_id");
  }

  void validate(int t, Document old, Document d) {
    int key = old == null ? 0 : num(old, ids[t]);
    if (d == null) {
      if (t == PRODUCTS) {
        require(
            list(INVENTORY).stream().noneMatch(x -> num(x, "product_id") == key),
            "Remove its inventory records first.");
        require(
            list(REVIEWS).stream().noneMatch(x -> num(x, "product_id") == key),
            "Remove its reviews first.");
        require(
            list(ORDERS).stream()
                .flatMap(x -> docs(x, "items").stream())
                .noneMatch(x -> num(x, "product_id") == key),
            "A purchased product must be kept.");
      }
      if (t == WAREHOUSES)
        require(
            list(INVENTORY).stream().noneMatch(x -> num(x, "warehouse_id") == key),
            "Warehouse still has inventory.");
      if (t == SUPPLIERS)
        require(
            list(PRODUCTS).stream().noneMatch(x -> num(x, "supplier_id") == key),
            "Reassign this supplier's products first.");
      if (t == CATEGORIES)
        require(
            list(PRODUCTS).stream().noneMatch(x -> num(sub(x, "category"), "category_id") == key)
                && list(CATEGORIES).stream().noneMatch(x -> num(x, "parent_category_id") == key),
            "Category has products or child categories.");
      if (t == INVENTORY)
        require(
            list(ORDERS).stream()
                .flatMap(x -> docs(x, "items").stream())
                .noneMatch(x -> stockKey(x).equals(stockKey(old))),
            "An order uses this inventory record.");
    }
    if (t == PEOPLE && old != null) {
      if (d == null || !d.containsKey("customer"))
        require(
            list(ORDERS).stream().noneMatch(x -> num(x, "customer_id") == key)
                && list(REVIEWS).stream().noneMatch(x -> num(x, "customer_id") == key),
            "Keep the customer role for existing orders and reviews.");
      if (d == null || !d.containsKey("employee"))
        require(
            list(PEOPLE).stream()
                .filter(x -> x.containsKey("employee"))
                .noneMatch(x -> num(sub(x, "employee"), "supervisor_id") == key),
            "Reassign supervised employees first.");
    }
    if (d == null) return;
    if (t == CATEGORIES || t == PEOPLE) {
      String field = t == CATEGORIES ? "parent_category_id" : "supervisor_id";
      Document link = t == CATEGORIES ? d : sub(d, "employee");
      Set<Integer> path = new HashSet<>(List.of(key));
      while (link != null && link.containsKey(field)) {
        int next = num(link, field);
        require(path.add(next), "A hierarchy cannot contain a cycle.");
        Document x = find(t, next);
        link = t == CATEGORIES ? x : sub(x, "employee");
      }
    }
    if (t == INVENTORY && old == null)
      require(
          list(t).stream().noneMatch(x -> stockKey(x).equals(stockKey(d))),
          "Edit the existing stock record instead.");
    if (t == REVIEWS)
      require(
          list(t).stream()
              .noneMatch(
                  x ->
                      num(x, "review_id") != key
                          && num(x, "customer_id") == num(d, "customer_id")
                          && num(x, "product_id") == num(d, "product_id")),
          "This customer already reviewed this product.");
    if (t == ORDERS) require(!docs(d, "items").isEmpty(), "Add at least one item.");
  }
}
