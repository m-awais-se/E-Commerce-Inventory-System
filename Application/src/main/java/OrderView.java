import java.time.LocalDate;
import java.util.*;
import javafx.collections.*;
import javafx.scene.control.*;
import org.bson.Document;

class OrderView extends RecordForm {
  final ObservableList<Document> lines = FXCollections.observableArrayList();
  final Label total = Main.text("", "section");
  final Label hint = Main.text("", "muted");

  OrderView(Main.Stockroom app, Document old) {
    super(app, old);
    lines.addAll(Store.docs(d, "items"));
  }

  void update() {
    d.put("items", new ArrayList<>(lines));
    total.setText("PKR " + Store.money(Store.total(d)));
    controls.get("customer_id").setDisable(old != null || !lines.isEmpty());
  }

  void build() {
    content.setPrefWidth(710);
    var customer =
        ref(
            "customer_id",
            "Customer",
            1,
            Store.num(d, "customer_id"),
            false,
            x -> x.containsKey("customer"));
    choice(
        "status",
        "Order status",
        d.getOrDefault("status", "PENDING").toString(),
        "PENDING",
        "SHIPPED",
        "DELIVERED");
    var product = ref("product_id", "Product", 0, 0, false, x -> true);
    var wh = ref("warehouse_id", "Warehouse", 6, 0, false, x -> true);
    field("quantity", "Quantity", 1);
    var add =
        Main.button(
            "Add item",
            "primary",
            () -> {
              try {
                var person = store.find(1, id("customer_id"));
                var item = store.find(0, id("product_id"));
                int qty = integer("quantity", 1, 99999999);
                CustomerRole buyer =
                    person.containsKey("employee")
                        ? new StaffCustomer(
                            id("customer_id"), Store.dec(person, "staff_discount_pct"))
                        : new Customer(id("customer_id"));
                var line =
                    new Document("product_id", id("product_id"))
                        .append("quantity", qty)
                        .append("unit_price", buyer.price(Store.dec(item, "unit_price")));
                if (item.getString("kind").equals("physical"))
                  line.put("warehouse_id", id("warehouse_id"));
                lines.add(line);
                update();
                warning.setText("");
              } catch (Exception ex) {
                warning.setText(ex.getMessage());
              }
            });
    add("add", " ", add);
    Runnable refresh =
        () -> {
          boolean digital =
              product.getValue() != null
                  && "digital".equals(store.find(0, id("product_id")).get("kind"));
          wh.setDisable(digital);
          String info =
              customer.getValue() == null
                  ? "Select a customer"
                  : "Discount "
                      + Store.dec(store.find(1, id("customer_id")), "staff_discount_pct")
                      + "%";
          if (product.getValue() != null) {
            info +=
                "   /   PKR "
                    + Store.money(Store.dec(store.find(0, id("product_id")), "unit_price"))
                    + " list";
            if (digital) info += "   /   Digital delivery";
            else if (wh.getValue() != null) {
              int count =
                  store.list(3).stream()
                      .filter(
                          x ->
                              Store.num(x, "product_id") == id("product_id")
                                  && Store.num(x, "warehouse_id") == id("warehouse_id"))
                      .mapToInt(x -> Store.num(x, "qty_on_hand"))
                      .sum();
              info += "   /   " + count + " on hand";
            }
          }
          hint.setText(info);
        };
    customer.setOnAction(x -> refresh.run());
    product.setOnAction(x -> refresh.run());
    wh.setOnAction(x -> refresh.run());
    refresh.run();
    var table = Main.table();
    table.setItems(lines);
    table.setPrefHeight(160);
    Main.columns(
        table,
        new String[] {"Product", "Warehouse", "Qty", "Paid / unit", "Subtotal"},
        x ->
            new String[] {
              store.label(0, Store.num(x, "product_id")),
              store.label(6, Store.num(x, "warehouse_id")),
              "" + x.get("quantity"),
              Store.money(Store.dec(x, "unit_price")),
              Store.money(Store.dec(x, "unit_price") * Store.num(x, "quantity"))
            });
    for (var c : table.getColumns()) c.setSortable(false);
    var remove =
        Main.button(
            "Remove item",
            "danger",
            () -> {
              int i = table.getSelectionModel().getSelectedIndex();
              if (i >= 0) {
                lines.remove(i);
                update();
              }
            });
    String invoice =
        old == null
            ? "Invoice created on save"
            : "Invoice #"
                + Store.sub(old, "invoice").get("invoice_id")
                + "    /    "
                + old.get("order_date");
    content
        .getChildren()
        .addAll(hint, Main.text(invoice, "caption"), table, Main.row(remove, Main.spacer(), total));

    update();
  }

  void read() {
    d.put("customer_id", id("customer_id"));
    d.put("status", must("status"));
    d.putIfAbsent("order_date", LocalDate.now().toString());
    for (int i = 0; i < lines.size(); i++) lines.get(i).put("line_no", i + 1);
    update();
  }
}
