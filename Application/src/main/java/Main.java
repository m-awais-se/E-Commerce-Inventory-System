import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import javafx.application.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import org.bson.Document;

public class Main {
  public static void main(String[] args) {
    java.util.logging.Logger.getLogger("org.mongodb.driver")
        .setLevel(java.util.logging.Level.WARNING);
    Application.launch(Stockroom.class, args);
  }

  public static class Stockroom extends Application {
    Stage window;
    final BorderPane root = new BorderPane();
    final VBox nav = new VBox(5);
    final ExecutorService queue =
        Executors.newSingleThreadExecutor(
            r -> {
              Thread t = new Thread(r);
              t.setDaemon(true);
              return t;
            });
    Store store;
    // One isolated demo session per application launch.
    DemoDB demo;

    enum Mode {
      ORACLE,
      MONGO,
      DEMO
    }

    int page = -1;

    public void start(Stage stage) {
      window = stage;
      stage.setTitle("Stockroom   /   E-Commerce & Inventory");
      Scene scene = new Scene(root, 1220, 780);
      scene.getStylesheets().add(Main.class.getResource("/style.css").toExternalForm());
      stage.setScene(scene);
      stage.setMinWidth(995);
      stage.setMinHeight(640);
      stage.setMaximized(true);
      stage.show();
      connect();
    }

    public void stop() {
      if (store != null) store.close();
      queue.shutdown();
    }

    void run(Callable<Void> job, Runnable success) {
      root.setDisable(true);
      root.setCursor(Cursor.WAIT);
      queue.submit(
          () -> {
            try {
              job.call();
              Platform.runLater(
                  () -> {
                    ready();
                    success.run();
                  });
            } catch (Exception ex) {
              Platform.runLater(
                  () -> {
                    ready();
                    error(ex);
                  });
            }
          });
    }

    void ready() {
      root.setDisable(false);
      root.setCursor(Cursor.DEFAULT);
    }

    void connect() {
      root.setLeft(null);
      var left =
          new VBox(
              18,
              text("STOCKROOM    /    CSC371", "eyebrow"),
              text("E-Commerce &\nInventory", "hero"),
              text("Manage orders, products and stock.", "intro"));
      left.getStyleClass().add("cover");
      left.setAlignment(Pos.CENTER_LEFT);
      left.setPrefWidth(385);
      var right =
          new VBox(
              16,
              text("Choose a workspace", "title"),
              text("Use a database or practise with sample data.", "muted"),
              choice(Mode.ORACLE, "SQL", "Oracle", "Relational tables"),
              choice(Mode.MONGO, "{}", "MongoDB", "Document collections"),
              choice(Mode.DEMO, "▶", "Demo Mode", "Offline · resets on restart"));
      right.getStyleClass().add("chooser");
      right.setPrefWidth(420);
      right.setAlignment(Pos.CENTER_LEFT);
      if (store != null)
        right.getChildren().add(button("Back to " + store.name(), "quiet", () -> show(page)));
      var panel = new HBox(left, right);
      panel.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
      root.setCenter(new StackPane(panel));
    }

    Button choice(Mode mode, String symbol, String title, String subtitle) {
      var icon = text(symbol, "engine");
      var details = new VBox(4, text(title, "section"), text(subtitle, "muted"));
      var b = button("", "choiceTile", () -> open(mode));
      b.setAccessibleText("Open " + title);
      b.setGraphic(row(icon, details, spacer(), text("→", "arrow")));
      b.setMaxWidth(Double.MAX_VALUE);
      return b;
    }

    void open(Mode mode) {
      run(
          () -> {
            Store next;
            if (mode == Mode.DEMO) {
              if (demo == null) demo = new DemoDB();
              next = demo;
            } else {
              next = DatabaseConfig.open(mode == Mode.ORACLE);
            }
            try {
              next.load();
            } catch (Exception e) {
              next.close();
              throw e;
            }
            if (store != null) store.close();
            store = next;
            return null;
          },
          () -> show(-1));
    }

    void refresh() {
      run(
          () -> {
            store.load();
            return null;
          },
          () -> show(page));
    }

    void commit(int t, Document old, Document d) {
      run(
          () -> {
            store.write(t, old, d);
            try {
              store.load();
            } catch (Exception e) {
              throw new Exception(
                  "Saved, but refresh failed. Reconnect before continuing. " + e.getMessage());
            }
            return null;
          },
          () -> show(page));
    }

    void show(int t) {
      page = t;
      nav.getChildren().clear();
      nav.getStyleClass().setAll("nav");
      nav.setPrefWidth(204);
      nav.getChildren().addAll(text("Stockroom", "brand"), text("WORKSPACE", "group"));
      for (int i : new int[] {-1, 2, 0, 3, 1, 7, 4, 5, 6}) {
        if (i == 4) nav.getChildren().add(text("DIRECTORY", "group"));
        var b =
            button(
                i < 0 ? "Overview" : Store.sections[i], i == t ? "active" : "link", () -> show(i));
        b.setMaxWidth(Double.MAX_VALUE);
        nav.getChildren().add(b);
      }
      Region space = new Region();
      VBox.setVgrow(space, Priority.ALWAYS);
      var swap = button("Switch workspace", "switcher", this::connect);
      swap.setMaxWidth(Double.MAX_VALUE);
      nav.getChildren()
          .addAll(
              space,
              text(
                  store instanceof DemoDB
                      ? "●   Demo · temporary"
                      : "●   " + store.name() + " connected",
                  "online"),
              swap);
      root.setLeft(nav);
      var body = new VBox(19);
      body.setPadding(new Insets(28));
      String title = t < 0 ? "Overview" : Store.sections[t];
      var head = row(text(title, "title"), spacer(), button("Refresh", "quiet", this::refresh));
      if (t >= 0)
        head.getChildren()
            .add(button(t == 2 ? "+   New order" : "+   Add record", "primary", () -> edit(null)));
      body.getChildren().add(head);
      if (t < 0) new Dashboard(this, body);
      else catalogue(body);
      root.setCenter(body);
    }

    void edit(Document d) {
      if (page == 2) new OrderView(this, d).open();
      else new RecordForm(this, d).open();
    }

    void catalogue(VBox body) {
      var table = table();
      String[] cols =
          switch (page) {
            case 0 -> new String[] {"ID", "Product", "Category", "Type", "Price (PKR)", "Supplier"};
            case 1 -> new String[] {"ID", "Full name", "Role", "Email", "Phones"};
            case 2 -> new String[] {"Order", "Customer", "Date", "Status", "Lines", "Total (PKR)"};
            case 3 -> new String[] {"Warehouse", "Product", "On hand", "Reorder at", "Stock"};
            case 4 -> new String[] {"ID", "Category", "Parent"};
            case 5 -> new String[] {"ID", "Supplier", "Contact email"};
            case 6 -> new String[] {"ID", "Warehouse", "City"};
            default -> new String[] {"ID", "Customer", "Product", "Rating", "Comment", "Date"};
          };
      columns(table, cols, d -> cells(page, d));
      var search = new TextField();
      search.setPromptText("Search " + Store.sections[page].toLowerCase(Locale.ROOT) + "…");
      HBox.setHgrow(search, Priority.ALWAYS);
      var count = text("", "muted");
      var low = new CheckBox("Low stock only");
      low.setManaged(page == 3);
      low.setVisible(page == 3);
      Runnable filter =
          () -> {
            String q = search.getText().strip().toLowerCase(Locale.ROOT);
            table
                .getItems()
                .setAll(
                    store.list(page).stream()
                        .filter(d -> !low.isSelected() || Store.low(d))
                        .filter(
                            d ->
                                String.join(" ", cells(page, d))
                                    .toLowerCase(Locale.ROOT)
                                    .contains(q))
                        .toList());
            count.setText(table.getItems().size() + " records");
          };
      search.textProperty().addListener((o, a, b) -> filter.run());
      low.setOnAction(e -> filter.run());
      filter.run();
      var selection = table.getSelectionModel().selectedItemProperty();
      var edit =
          button(
              page == 2 ? "Order & invoice" : "Edit record",
              "primary",
              () -> edit(selection.get()));
      var del =
          button(
              "Delete",
              "danger",
              () -> {
                Document d = selection.get();
                if (new Alert(
                            Alert.AlertType.CONFIRMATION,
                            "Delete this record? " + String.join("  /  ", cells(page, d)),
                            ButtonType.CANCEL,
                            ButtonType.YES)
                        .showAndWait()
                        .orElse(null)
                    == ButtonType.YES) commit(page, d, null);
              });
      edit.disableProperty().bind(selection.isNull());
      del.disableProperty().bind(selection.isNull());
      table.setOnMouseClicked(
          e -> {
            if (e.getClickCount() == 2 && selection.get() != null) edit(selection.get());
          });
      var card =
          new VBox(
              14,
              row(search, low, count),
              table,
              row(text("Select a row to manage it.", "muted"), spacer(), del, edit));
      card.getStyleClass().add("card");
      VBox.setVgrow(card, Priority.ALWAYS);
      VBox.setVgrow(table, Priority.ALWAYS);
      body.getChildren().add(card);
    }

    String[] cells(int t, Document d) {
      String id = "" + Store.num(d, Store.ids[t]), n = d.getString("name");
      return switch (t) {
        case 0 ->
            new String[] {
              id,
              n,
              Store.sub(d, "category").getString("name"),
              d.getString("kind"),
              Store.money(Store.dec(d, "unit_price")),
              store.label(5, Store.num(d, "supplier_id"))
            };
        case 1 ->
            new String[] {
              id,
              d.get("first_name") + " " + d.get("last_name"),
              d.containsKey("employee")
                  ? d.containsKey("customer") ? "Staff customer" : "Employee"
                  : "Customer",
              d.getString("email"),
              String.join(", ", d.getList("phones", String.class))
            };
        case 2 ->
            new String[] {
              "#" + id,
              store.label(1, Store.num(d, "customer_id")),
              d.getString("order_date"),
              d.getString("status"),
              "" + Store.docs(d, "items").size(),
              Store.money(Store.total(d))
            };
        case 3 ->
            new String[] {
              store.label(6, Store.num(d, "warehouse_id")),
              store.label(0, Store.num(d, "product_id")),
              "" + d.get("qty_on_hand"),
              "" + d.get("reorder_level"),
              Store.low(d) ? "Low stock" : "In stock"
            };
        case 4 -> new String[] {id, n, store.label(4, Store.num(d, "parent_category_id"))};
        case 5 -> new String[] {id, n, d.getString("contact_email")};
        case 6 -> new String[] {id, n, d.getString("city")};
        default ->
            new String[] {
              id,
              store.label(1, Store.num(d, "customer_id")),
              store.label(0, Store.num(d, "product_id")),
              d.get("rating") + " / 5",
              d.getString("comments"),
              d.getString("reviewed_on")
            };
      };
    }
  }

  static void style(Dialog<?> d) {
    d.getDialogPane().getStylesheets().add(Main.class.getResource("/style.css").toExternalForm());
  }

  static void error(Exception e) {
    var a =
        new Alert(
            Alert.AlertType.ERROR,
            Objects.toString(e.getMessage(), e.toString())
                .replaceAll("mongodb(\\+srv)?://[^@\\s]+@", "mongodb://***@"));
    a.setHeaderText("Please check the operation");
    a.setResizable(true);
    a.showAndWait();
  }

  static Label text(String s, String css) {
    var l = new Label(s);
    l.getStyleClass().add(css);
    return l;
  }

  static Button button(String s, String css, Runnable action) {
    var b = new Button(s);
    b.getStyleClass().add(css);
    b.setOnAction(e -> action.run());
    return b;
  }

  static HBox row(Node... nodes) {
    var h = new HBox(12, nodes);
    h.setAlignment(Pos.CENTER_LEFT);
    return h;
  }

  static Region spacer() {
    var r = new Region();
    HBox.setHgrow(r, Priority.ALWAYS);
    return r;
  }

  static TableView<Document> table() {
    var t = new TableView<Document>();
    t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    t.setPlaceholder(text("No matching records", "muted"));
    t.setFixedCellSize(42);
    return t;
  }

  static void columns(TableView<Document> t, String[] names, Function<Document, String[]> values) {
    for (int i = 0; i < names.length; i++) {
      final int k = i;
      String title = names[i];
      var c = new TableColumn<Document, String>(title);
      c.setCellValueFactory(x -> new SimpleStringProperty(values.apply(x.getValue())[k]));
      c.setPrefWidth(
          switch (title) {
            case "ID", "Lines", "Order", "Rating", "Qty" -> 70;
            case "Product", "Full name", "Comment", "Email" -> 190;
            default -> 140;
          });
      if (title.equals("Stock") || title.equals("Status"))
        c.setCellFactory(
            col ->
                new TableCell<>() {
                  protected void updateItem(String s, boolean empty) {
                    super.updateItem(s, empty);
                    setGraphic(
                        empty || s == null
                            ? null
                            : text(
                                s, s.equals("Low stock") || s.equals("PENDING") ? "warn" : "good"));
                  }
                });
      t.getColumns().add(c);
    }
  }
}
