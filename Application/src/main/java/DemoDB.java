import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.bson.Document;

/** Session-only data for practising the UI. No configuration, network or disk writes. */
final class DemoDB extends Store {
  private final int[] next = new int[sections.length];
  private int nextInvoice;

  DemoDB() throws IOException {
    try (var in = DemoDB.class.getResourceAsStream("/demo-data.json")) {
      if (in == null)
        throw new IOException(
            "Missing demo-data.json in src/main/resources. Rebuild the Maven project.");
      var seed = Document.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
      for (int t = 0; t < sections.length; t++) {
        var entries = seed.getList(sections[t], Document.class);
        if (entries == null) throw new IOException("Missing demo records for " + sections[t]);
        list(t).addAll(entries);
        for (var d : entries) next[t] = Math.max(next[t], num(d, ids[t]));
        next[t]++;
      }
      nextInvoice =
          list(ORDERS).stream().mapToInt(o -> num(sub(o, "invoice"), "invoice_id")).max().orElse(0)
              + 1;
    }
  }

  String name() {
    return "Demo Mode";
  }

  void load() {} // Refresh and switching back preserve the session.

  public void close() {}

  @Override
  void write(int t, Document old, Document value) {
    validate(t, old, value);
    var records = list(t);
    int index = old == null ? -1 : records.indexOf(old);
    require(old == null || index >= 0, "Record changed. Refresh and retry.");
    Document d = value == null ? null : copy(value);
    if (d != null) {
      String unique =
          switch (t) {
            case PEOPLE -> "email";
            case SUPPLIERS -> "contact_email";
            case CATEGORIES -> "name";
            default -> null;
          };
      if (unique != null)
        for (int i = 0; i < records.size(); i++) {
          if (i != index)
            require(
                !d.getString(unique).equalsIgnoreCase(records.get(i).getString(unique)),
                t == CATEGORIES ? "Category already exists." : "Email already registered.");
        }
      if (t != INVENTORY) d.put(ids[t], old == null ? next[t] : old.get(ids[t]));
    }
    if (t == ORDERS) applyOrder(old, d);
    if (t == CATEGORIES && old != null && d != null) {
      for (var product : list(PRODUCTS)) {
        if (num(sub(product, "category"), "category_id") == num(old, "category_id"))
          product.put("category", copy(d));
      }
    }
    if (d == null) records.remove(index);
    else if (old != null) records.set(index, d);
    else {
      if (t == ORDERS) records.addFirst(d);
      else records.add(d);
      if (t != INVENTORY) next[t]++;
    }
  }

  private void applyOrder(Document old, Document order) {
    // Stage the new balances first. A rejected line must not change other items.
    Map<String, Integer> balance = new HashMap<>();
    for (var stock : list(INVENTORY)) balance.put(stockKey(stock), num(stock, "qty_on_hand"));
    if (old != null) adjust(balance, old, 1);
    if (order != null) {
      adjust(balance, order, -1);
      Document invoice =
          old == null
              ? new Document("invoice_id", nextInvoice++)
                  .append("issued_on", order.get("order_date"))
              : copy(sub(old, "invoice"));
      invoice.put("total_amount", total(order));
      order.put("invoice", invoice);
    }
    for (var stock : list(INVENTORY)) stock.put("qty_on_hand", balance.get(stockKey(stock)));
  }

  private void adjust(Map<String, Integer> balance, Document order, int sign) {
    for (var line : docs(order, "items")) {
      int id = num(line, "product_id");
      var product = find(PRODUCTS, id);
      require(product != null, "Unknown product.");
      int qty = num(line, "quantity");
      require(qty > 0, "Quantity must be positive.");
      if ("digital".equals(product.get("kind"))) continue;
      String key = stockKey(line);
      require(
          balance.containsKey(key),
          "No inventory for " + label(PRODUCTS, id) + " in this warehouse.");
      int result = Math.addExact(balance.get(key), sign * qty);
      require(
          result >= 0,
          "Insufficient stock for " + label(PRODUCTS, id) + ". Available: " + balance.get(key));
      balance.put(key, result);
    }
  }
}
