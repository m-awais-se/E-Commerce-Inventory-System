import java.util.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.bson.Document;

class Dashboard {
  Dashboard(Main.Stockroom app, VBox body) {
    var store = app.store;
    int people = (int) store.list(1).stream().filter(p -> p.containsKey("customer")).count();
    var low = store.list(3).stream().filter(Store::low).toList();
    var cards = Main.row();
    int[] counts = {people, store.list(0).size(), store.list(2).size(), low.size()};
    String[] titles = {"Customers", "Products", "Orders", "Low stock"};
    for (int i = 0; i < 4; i++) {
      int target = new int[] {1, 0, 2, 3}[i];
      var box =
          new VBox(
              10,
              Main.text(titles[i], "caption"),
              Main.text("" + counts[i], i == 3 ? "amber" : "metric"));
      box.setPrefWidth(1);
      box.setMinWidth(120);
      HBox.setHgrow(box, Priority.ALWAYS);
      box.getStyleClass().add("metricCard");
      box.setOnMouseClicked(e -> app.show(target));
      cards.getChildren().add(box);
    }
    var revenue = new HashMap<String, Double>();
    for (Document o : store.list(2))
      if ("DELIVERED".equals(o.get("status")))
        for (var i : Store.docs(o, "items")) {
          var p = store.find(0, Store.num(i, "product_id"));
          String name = p == null ? "Unknown" : Store.sub(p, "category").getString("name");
          revenue.merge(name, Store.num(i, "quantity") * Store.dec(i, "unit_price"), Double::sum);
        }
    double sum = revenue.values().stream().mapToDouble(x -> x).sum();
    var chart =
        new VBox(
            11,
            Main.text("Delivered revenue", "light"),
            Main.text("PKR " + Store.money(sum), "amount"));
    chart.getStyleClass().add("feature");
    chart.setPrefWidth(390);
    HBox.setHgrow(chart, Priority.ALWAYS);
    revenue.entrySet().stream()
        .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
        .limit(4)
        .forEach(
            e -> {
              var bar = new ProgressBar(sum == 0 ? 0 : e.getValue() / sum);
              bar.setMaxWidth(Double.MAX_VALUE);
              chart
                  .getChildren()
                  .add(
                      new VBox(
                          4,
                          Main.row(
                              Main.text(e.getKey(), "light"),
                              Main.spacer(),
                              Main.text(Store.money(e.getValue()), "light")),
                          bar));
            });
    var stock =
        new VBox(
            14,
            Main.row(
                Main.text("Reorder watch", "section"),
                Main.spacer(),
                Main.button("Inventory", "quiet", () -> app.show(3))));
    stock.getStyleClass().add("card");
    stock.setPrefWidth(420);
    HBox.setHgrow(stock, Priority.ALWAYS);
    if (low.isEmpty()) stock.getChildren().add(Main.text("No low stock records", "muted"));
    low.stream()
        .sorted(Comparator.comparingInt(x -> Store.num(x, "qty_on_hand")))
        .limit(3)
        .forEach(
            x ->
                stock
                    .getChildren()
                    .add(
                        Main.row(
                            new VBox(
                                3,
                                Main.text(store.label(0, Store.num(x, "product_id")), "caption"),
                                Main.text(store.label(6, Store.num(x, "warehouse_id")), "muted")),
                            Main.spacer(),
                            Main.text(x.get("qty_on_hand") + " left", "warn"))));
    var table = Main.table();
    Main.columns(
        table,
        new String[] {"Order", "Customer", "Date", "Status", "Lines", "Total (PKR)"},
        d -> app.cells(2, d));
    table
        .getItems()
        .setAll(
            store.list(2).stream()
                .sorted(
                    Comparator.comparing((Document d) -> d.getString("order_date"))
                        .thenComparingInt(d -> Store.num(d, "order_id"))
                        .reversed())
                .limit(5)
                .toList());
    table.setPrefHeight(245);
    table.setMinHeight(95);
    var recent =
        new VBox(
            12,
            Main.row(
                Main.text("Recent orders", "section"),
                Main.spacer(),
                Main.button("All orders", "quiet", () -> app.show(2))),
            table);
    recent.getStyleClass().add("card");
    var inner = new VBox(16, cards, Main.row(chart, stock), recent);
    inner.setPadding(new javafx.geometry.Insets(0, 6, 0, 0));
    var scroll = new ScrollPane(inner);
    scroll.setFitToWidth(true);
    scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
    VBox.setVgrow(scroll, Priority.ALWAYS);
    body.getChildren().add(scroll);
  }
}
