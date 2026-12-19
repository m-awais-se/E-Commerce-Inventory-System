import java.sql.*;
import java.util.*;
import org.bson.Document;

class OracleDB extends Store {
  private final Connection con;

  OracleDB(String url, String user, String password) throws SQLException {
    DriverManager.setLoginTimeout(7);
    con = DriverManager.getConnection(url, user, password);
    con.setAutoCommit(false);
  }

  String name() {
    return "Oracle";
  }

  public void close() {
    try {
      con.close();
    } catch (SQLException ignored) {
    }
  }

  private PreparedStatement bind(String sql, Object... args) throws SQLException {
    PreparedStatement p = con.prepareStatement(sql);
    for (int i = 0; i < args.length; i++) p.setObject(i + 1, args[i]);
    return p;
  }

  private int run(String sql, Object... args) throws SQLException {
    try (var p = bind(sql, args)) {
      return p.executeUpdate();
    }
  }

  private List<Document> query(String sql, Object... args) throws SQLException {
    List<Document> out = new ArrayList<>();
    try (var p = bind(sql, args);
        var r = p.executeQuery()) {
      var m = r.getMetaData();
      while (r.next()) {
        Document d = new Document();
        for (int i = 1; i <= m.getColumnCount(); i++) {
          String k = m.getColumnLabel(i).toLowerCase(Locale.ROOT);
          Object v = r.getObject(i);
          if (v == null) continue;
          if (v instanceof Number n) {
            if (m.getScale(i) > 0) v = n.doubleValue();
            else v = n.intValue();
          } else if (v instanceof java.util.Date) v = r.getDate(i).toString();
          d.put(k, v);
        }
        out.add(d);
      }
    }
    return out;
  }

  private int next(String sequence) throws SQLException {
    return num(query("select " + sequence + "_seq.nextval as n from dual").getFirst(), "n");
  }

  private static Document fields(Document d, String names) {
    Document out = new Document();
    for (String k : names.split(" ")) out.put(k, d.get(k));
    return out;
  }

  private static Document link(String k, Object v) {
    return new Document(k, v);
  }

  private static Document dates(Document d) {
    for (String k :
        List.of("date_of_birth", "hire_date", "registered_on", "order_date", "reviewed_on"))
      if (d.get(k) instanceof String s) d.put(k, java.sql.Date.valueOf(s));
    return d;
  }

  // Only hard-coded table and column names are used. All values are bound.
  private void save(String table, Document where, Document values) throws SQLException {
    String test = String.join(" AND ", where.keySet().stream().map(k -> k + "=?").toList());
    List<Object> args = new ArrayList<>(dates(values).values());
    args.addAll(where.values());
    if (!values.isEmpty()) {
      String set = String.join(",", values.keySet().stream().map(k -> k + "=?").toList());
      if (run("UPDATE " + table + " SET " + set + " WHERE " + test, args.toArray()) > 0) return;
    }
    values.putAll(where);
    run(
        "INSERT INTO "
            + table
            + " ("
            + String.join(",", values.keySet())
            + ") VALUES ("
            + String.join(",", Collections.nCopies(values.size(), "?"))
            + ")",
        args.toArray());
  }

  void load() throws SQLException {
    rows.clear();
    rows.put(CATEGORIES, query("select * from category order by category_id"));
    rows.put(
        PRODUCTS,
        query(
            "select p.*,f.weight_kg,f.dimensions,g.download_url,g.file_size_mb from product p left"
                + " join physical_product f on p.product_id=f.product_id left join digital_product"
                + " g on g.product_id=p.product_id order by p.product_id"));
    for (var d : list(PRODUCTS)) {
      d.put("kind", d.remove("physical_id") != null ? "physical" : "digital");
      d.remove("digital_id");
      d.put("category", find(CATEGORIES, num(d, "category_id")));
      d.remove("category_id");
    }
    rows.put(
        PEOPLE,
        query(
            "select p.*,s.staff_discount_pct from person p left join staff_customer s on"
                + " p.person_id=s.person_id order by p.person_id"));
    for (var p : list(PEOPLE)) p.put("phones", new ArrayList<String>());
    for (var ph : query("select * from person_phone order by phone_no"))
      find(PEOPLE, num(ph, "person_id"))
          .getList("phones", String.class)
          .add(ph.getString("phone_no"));
    for (String role : List.of("customer", "employee"))
      for (var r : query("select * from " + role)) find(PEOPLE, num(r, "person_id")).put(role, r);
    rows.put(SUPPLIERS, query("select * from supplier order by supplier_id"));
    rows.put(WAREHOUSES, query("select * from warehouse order by warehouse_id"));
    for (var a :
        query(
            "select o.customer_id,o.supplier_id,o.warehouse_id,a.street,a.city,a.postal_code from"
                + " address_owner o join address a on a.owner_id=o.owner_id order by"
                + " a.address_id")) {
      int t =
          a.containsKey("customer_id")
              ? PEOPLE
              : a.containsKey("supplier_id") ? SUPPLIERS : WAREHOUSES;
      Document owner = find(t, num(a, t == PEOPLE ? "customer_id" : ids[t]));
      owner.putIfAbsent("addresses", new ArrayList<Document>());
      docs(owner, "addresses").add(fields(a, "street city postal_code"));
    }
    rows.put(ORDERS, query("select * from orders order by order_id desc"));
    for (var o : list(ORDERS)) o.put("items", new ArrayList<Document>());
    for (var i : query("select * from order_item order by line_no"))
      docs(find(ORDERS, num(i, "order_id")), "items").add(i);
    for (var v : query("select * from invoice")) find(ORDERS, num(v, "order_id")).put("invoice", v);
    rows.put(INVENTORY, query("select * from inventory order by warehouse_id,product_id"));
    rows.put(REVIEWS, query("select * from review order by review_id"));
    con.commit();
  }

  private void addresses(int t, int id, Document d) throws SQLException {
    String k = t == PEOPLE ? "customer_id" : ids[t];
    var owners = query("select owner_id from address_owner where " + k + "=?", id);
    if (d == null || docs(d, "addresses").isEmpty()) {
      run("delete from address_owner where " + k + "=?", id);
      return;
    }
    int owner;
    if (owners.isEmpty()) {
      owner = next("owner");
      run("insert into address_owner (owner_id," + k + ") values (?,?)", owner, id);
    } else owner = num(owners.getFirst(), "owner_id");
    run("delete from address where owner_id=?", owner);
    for (var a : docs(d, "addresses"))
      run(
          "insert into address values (address_seq.nextval,?,?,?,?)",
          owner,
          a.get("street"),
          a.get("city"),
          a.get("postal_code"));
  }

  void write(int t, Document old, Document d) throws Exception {
    try {
      validate(t, old, d);
      String[] seq = {
        "product", "person", "order", "", "category", "supplier", "warehouse", "review"
      };
      String[] table = {
        "product", "person", "orders", "inventory", "category", "supplier", "warehouse", "review"
      };
      String k = ids[t];
      int id = old != null ? num(old, k) : t == INVENTORY ? num(d, k) : next(seq[t]);
      Document key = link(k, id);
      if (t == INVENTORY) key.put("product_id", (old == null ? d : old).get("product_id"));
      if (t == PEOPLE) {
        if (d != null) save("person", key, fields(d, "first_name last_name email date_of_birth"));
        run("delete from person_phone where person_id=?", id);
        run("delete from staff_customer where person_id=?", id);
        if (d == null || !d.containsKey("customer")) {
          addresses(t, id, null);
          run("delete from customer where person_id=?", id);
        } else {
          save("customer", key, fields(sub(d, "customer"), "loyalty_points registered_on"));
          addresses(t, id, d);
        }
        if (d == null || !d.containsKey("employee"))
          run("delete from employee where person_id=?", id);
        else
          save(
              "employee",
              key,
              fields(sub(d, "employee"), "hire_date salary job_type supervisor_id"));
        if (d != null) {
          for (String phone : d.getList("phones", String.class))
            run("insert into person_phone values (?,?)", id, phone);
          if (d.containsKey("staff_discount_pct"))
            run("insert into staff_customer values (?,?)", id, d.get("staff_discount_pct"));
        }
      }
      if (t == PRODUCTS) {
        String kind = (d == null ? old : d).getString("kind");
        String detail = kind.equals("physical") ? "physical_product" : "digital_product";
        if (d == null) run("delete from " + detail + " where product_id=?", id);
        else {
          Document data =
              fields(d, "name description unit_price supplier_id")
                  .append("category_id", sub(d, "category").get("category_id"));
          if (old == null) data.put(kind + "_id", id);
          save("product", key, data);
          save(
              detail,
              key,
              fields(
                  d,
                  kind.equals("physical") ? "weight_kg dimensions" : "download_url file_size_mb"));
        }
      }
      if (t == ORDERS) {
        if (old != null) run("delete from order_item where order_id=?", id);
        if (d != null) {
          save("orders", key, fields(d, "customer_id order_date status"));
          for (var i : docs(d, "items"))
            run(
                "insert into"
                    + " order_item(order_id,line_no,product_id,warehouse_id,quantity,unit_price)"
                    + " values(?,?,?,?,?,?)",
                id,
                i.get("line_no"),
                i.get("product_id"),
                i.get("warehouse_id"),
                i.get("quantity"),
                i.get("unit_price"));
        }
      }
      if (t == SUPPLIERS || t == WAREHOUSES) {
        if (d != null)
          save(table[t], key, fields(d, t == SUPPLIERS ? "name contact_email" : "name city"));
        addresses(t, id, d);
      }
      if (d == null) {
        if (t == INVENTORY)
          run(
              "delete from inventory where warehouse_id=? and product_id=?",
              id,
              key.get("product_id"));
        else run("delete from " + table[t] + " where " + k + "=?", id);
      } else
        switch (t) {
          case CATEGORIES -> save("category", key, fields(d, "name parent_category_id"));
          case REVIEWS ->
              save("review", key, fields(d, "customer_id product_id rating comments reviewed_on"));
          case INVENTORY -> save("inventory", key, fields(d, "qty_on_hand reorder_level"));
        }
      con.commit();
    } catch (Exception e) {
      con.rollback();
      throw e;
    }
  }
}
