import java.time.LocalDate;
import java.util.*;
import java.util.function.Predicate;
import javafx.event.ActionEvent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.bson.Document;

class RecordForm {
  final Main.Stockroom app;
  final Store store;
  final Document old, d;
  final int t;
  final Dialog<ButtonType> dialog = new Dialog<>();
  final VBox content = new VBox(14);
  final GridPane grid = new GridPane();
  final Map<String, Control> controls = new LinkedHashMap<>();
  final Map<String, VBox> boxes = new HashMap<>();
  final ButtonType save;
  final Label warning = Main.text("", "validation");

  RecordForm(Main.Stockroom app, Document old) {
    this.app = app;
    store = app.store;
    save =
        new ButtonType(
            old == null ? (app.page == 2 ? "Place order" : "Add record") : "Save changes",
            ButtonBar.ButtonData.OK_DONE);
    t = app.page;
    this.old = old;
    d = Store.copy(old);
    dialog.initOwner(app.window);
    Main.style(dialog);
    dialog.setTitle(Store.sections[t] + "  /  " + store.name());
    grid.setHgap(15);
    grid.setVgap(12);
    for (int i = 0; i < 2; i++) {
      var c = new ColumnConstraints();
      c.setPercentWidth(50);
      grid.getColumnConstraints().add(c);
    }
    String heading = (old == null ? "New record" : "Edit record") + "    /    " + Store.sections[t];
    content.getChildren().addAll(Main.text(heading, "section"), grid);
    content.setPrefWidth(565);
    warning.setWrapText(true);
    warning.setMaxWidth(550);
    var scroll = new ScrollPane(content);
    scroll.setFitToWidth(true);
    scroll.setPrefViewportHeight(t == 2 ? 515 : t == 1 ? 440 : 350);
    scroll.setPrefViewportWidth(600);
    dialog.getDialogPane().setContent(new VBox(8, scroll, warning));
    dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, save);
  }

  void add(String key, String label, Control field) {
    var box = new VBox(5, Main.text(label, "caption"), field);
    field.setMaxWidth(Double.MAX_VALUE);
    controls.put(key, field);
    boxes.put(key, box);
    reflow();
  }

  void reflow() {
    grid.getChildren().clear();
    int i = 0;
    for (String k : controls.keySet())
      if (boxes.get(k).isVisible()) {
        grid.add(boxes.get(k), i % 2, i / 2);
        i++;
      }
  }

  void visible(String keys, boolean on) {
    for (String k : keys.split(" ")) boxes.get(k).setVisible(on);
    reflow();
  }

  void field(String k, String label) {
    field(k, label, d.getOrDefault(k, ""));
  }

  void field(String k, String label, Object initial) {
    add(k, label, new TextField(Objects.toString(initial, "")));
  }

  ComboBox<String> choice(String k, String label, String selected, String... options) {
    var c = new ComboBox<String>();
    c.getItems().addAll(options);
    c.setValue(selected);
    add(k, label, c);
    return c;
  }

  ComboBox<String> ref(
      String k,
      String title,
      int group,
      int selected,
      boolean optional,
      Predicate<Document> filter) {
    var c = choice(k, title, null);
    if (optional) {
      c.getItems().add("—");
      c.setValue("—");
    }
    for (var x : store.list(group))
      if (filter.test(x)) {
        int id = Store.num(x, Store.ids[group]);
        String s = id + " · " + store.label(group, id);
        c.getItems().add(s);
        if (id == selected) c.setValue(s);
      }
    return c;
  }

  String value(String k) {
    Control c = controls.get(k);
    return c instanceof TextField f
        ? f.getText().strip()
        : Objects.toString(((ComboBox<?>) c).getValue(), "");
  }

  String must(String k) {
    String s = value(k);
    Store.require(!s.isEmpty() && !s.equals("—"), title(k) + " is required.");
    return s;
  }

  String title(String k) {
    return ((Label) boxes.get(k).getChildren().getFirst()).getText();
  }

  int id(String k) {
    return Integer.parseInt(must(k).split(" ")[0]);
  }

  void optionalId(Document x, String k) {
    x.remove(k);
    if (!value(k).equals("—") && !value(k).isBlank()) x.put(k, id(k));
  }

  int integer(String k, int min, int max) {
    try {
      int v = Integer.parseInt(must(k));
      Store.require(
          v >= min && v <= max, title(k) + " must be between " + min + " and " + max + ".");
      return v;
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException(title(k) + " needs a whole number.");
    }
  }

  double amount(String k, double minimum) {
    try {
      String raw = must(k);
      if (k.equals("unit_price") || k.equals("salary")) {
        // Accept ungrouped, international and South Asian grouping, with a decimal point.
        Store.require(
            raw.matches(
                "(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+|[0-9]{1,2}(?:,[0-9]{2})+,[0-9]{3})(?:[.][0-9]{1,2})?"),
            title(k) + " needs a valid amount, e.g. 6500, 6,500 or 6,500.50.");
        raw = raw.replace(",", "");
      }
      var n = new java.math.BigDecimal(raw);
      Store.require(
          n.scale() <= (k.equals("weight_kg") ? 3 : 2)
              && n.doubleValue() >= minimum
              && n.doubleValue() < 1e10,
          "Check " + title(k) + " (minimum " + minimum + ", check decimal places).");
      return n.doubleValue();
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException(title(k) + " needs a number.");
    }
  }

  String date(String k) {
    try {
      return LocalDate.parse(must(k)).toString();
    } catch (java.time.format.DateTimeParseException e) {
      throw new IllegalArgumentException(title(k) + " needs YYYY-MM-DD.");
    }
  }

  void address() {
    var a = Store.docs(d, "addresses").stream().findFirst().orElse(new Document());
    field("street", "Street (optional)", a.get("street"));
    field("address_city", "Address city", a.get("city"));
    field("postal_code", "Postal code", a.get("postal_code"));
  }

  void readAddress() {
    var addresses = new ArrayList<>(Store.docs(d, "addresses"));
    if (!addresses.isEmpty()) addresses.removeFirst();
    if (!(value("street") + value("address_city") + value("postal_code")).isBlank())
      addresses.addFirst(
          new Document("street", must("street"))
              .append("city", must("address_city"))
              .append("postal_code", must("postal_code")));
    d.put("addresses", addresses);
  }

  void build() {
    String today = LocalDate.now().toString();
    switch (t) {
      case Store.PRODUCTS -> {
        field("name", "Product name");
        field(
            "unit_price",
            "Unit price · PKR",
            old == null ? "" : Store.money(Store.dec(d, "unit_price")));
        ((TextField) controls.get("unit_price")).setPromptText("e.g. 6,500.00");
        var kind =
            choice(
                "kind",
                "Product type",
                d.getOrDefault("kind", "physical").toString(),
                "physical",
                "digital");
        kind.setDisable(old != null);
        ref(
            "category",
            "Category",
            4,
            old == null ? 0 : Store.num(Store.sub(d, "category"), "category_id"),
            false,
            x -> true);
        ref("supplier_id", "Supplier (optional)", 5, Store.num(d, "supplier_id"), true, x -> true);
        field("description", "Description (optional)");
        field("weight_kg", "Weight · kg");
        field("dimensions", "Dimensions");
        field("download_url", "Download URL");
        field("file_size_mb", "File size · MB");
        Runnable toggle =
            () -> {
              boolean physical = value("kind").equals("physical");
              visible("weight_kg dimensions", physical);
              visible("download_url file_size_mb", !physical);
            };
        kind.setOnAction(e -> toggle.run());
        toggle.run();
      }
      case Store.PEOPLE -> {
        field("first_name", "First name");
        field("last_name", "Last name");
        field("email", "Email");
        field("date_of_birth", "Birth date · YYYY-MM-DD");
        field(
            "phones",
            "Phones · comma separated",
            String.join(", ", d.getList("phones", String.class, List.of())));
        var role =
            choice(
                "role",
                "Role",
                d.containsKey("employee")
                    ? d.containsKey("customer") ? "Staff customer" : "Employee"
                    : "Customer",
                "Customer",
                "Employee",
                "Staff customer");
        var c = (Document) d.getOrDefault("customer", new Document());
        var e = (Document) d.getOrDefault("employee", new Document());
        field("registered_on", "Registration date", c.getOrDefault("registered_on", today));
        field("loyalty_points", "Loyalty points", c.getOrDefault("loyalty_points", 0));
        field("hire_date", "Hire date", e.getOrDefault("hire_date", today));
        field("salary", "Salary · PKR", e.get("salary"));
        field("job_type", "Job title", e.get("job_type"));
        ref(
            "supervisor_id",
            "Supervisor (optional)",
            1,
            Store.num(e, "supervisor_id"),
            true,
            x -> x.containsKey("employee") && x != old);
        field("staff_discount_pct", "Staff discount · %", d.getOrDefault("staff_discount_pct", 10));
        address();
        Runnable toggle =
            () -> {
              String r = value("role");
              visible(
                  "registered_on loyalty_points street address_city postal_code",
                  !r.equals("Employee"));
              visible("hire_date salary job_type supervisor_id", !r.equals("Customer"));
              visible("staff_discount_pct", r.equals("Staff customer"));
            };
        role.setOnAction(x -> toggle.run());
        toggle.run();
      }
      case Store.INVENTORY -> {
        ref("warehouse_id", "Warehouse", 6, Store.num(d, "warehouse_id"), false, x -> true)
            .setDisable(old != null);
        ref(
                "product_id",
                "Physical product",
                0,
                Store.num(d, "product_id"),
                false,
                x -> "physical".equals(x.get("kind")))
            .setDisable(old != null);
        field("qty_on_hand", "Quantity on hand");
        field("reorder_level", "Reorder level");
      }
      case Store.CATEGORIES -> {
        field("name", "Category name");
        ref(
            "parent_category_id",
            "Parent (optional)",
            4,
            Store.num(d, "parent_category_id"),
            true,
            x -> x != old);
      }
      case Store.SUPPLIERS -> {
        field("name", "Supplier");
        field("contact_email", "Contact email");
        address();
      }
      case Store.WAREHOUSES -> {
        field("name", "Warehouse");
        field("city", "City");
        address();
      }
      case Store.REVIEWS -> {
        ref(
            "customer_id",
            "Customer",
            1,
            Store.num(d, "customer_id"),
            false,
            x -> x.containsKey("customer"));
        ref("product_id", "Product", 0, Store.num(d, "product_id"), false, x -> true)
            .setDisable(old != null);
        field("rating", "Rating · 1 to 5");
        field("reviewed_on", "Review date", d.getOrDefault("reviewed_on", today));
        field("comments", "Comment (optional)");
      }
    }
  }

  void read() {
    if (controls.containsKey("name")) d.put("name", must("name"));
    switch (t) {
      case Store.PRODUCTS -> {
        d.put("unit_price", amount("unit_price", 0.01));
        d.put("kind", value("kind"));
        optionalId(d, "supplier_id");
        if (value("description").isEmpty()) d.remove("description");
        else d.put("description", value("description"));
        var category = Store.copy(store.find(4, id("category")));
        category.remove("_id");
        d.put("category", category);
        if (value("kind").equals("physical")) {
          d.put("weight_kg", amount("weight_kg", .001));
          d.put("dimensions", must("dimensions"));
        } else {
          d.put("file_size_mb", amount("file_size_mb", .01));
          d.put("download_url", must("download_url"));
        }
        d.putIfAbsent("reviews", new ArrayList<>());
      }
      case Store.PEOPLE -> {
        for (String k : List.of("first_name", "last_name", "email")) d.put(k, must(k));
        d.put("date_of_birth", date("date_of_birth"));
        d.put(
            "phones",
            Arrays.stream(value("phones").split(","))
                .map(String::strip)
                .filter(s -> !s.isEmpty())
                .distinct()
                .toList());
        var roles = new ArrayList<String>();
        for (String k : List.of("employee", "customer", "staff_discount_pct")) d.remove(k);
        if (!value("role").equals("Employee")) {
          roles.add("customer");
          readAddress();
          d.put(
              "customer",
              new Document("registered_on", date("registered_on"))
                  .append("loyalty_points", integer("loyalty_points", 0, 999999999)));
        } else d.remove("addresses");
        if (!value("role").equals("Customer")) {
          roles.add("employee");
          var e =
              new Document("hire_date", date("hire_date"))
                  .append("salary", amount("salary", .01))
                  .append("job_type", must("job_type"));
          optionalId(e, "supervisor_id");
          d.put("employee", e);
        }
        if (roles.size() == 2) {
          double pct = amount("staff_discount_pct", 0);
          Store.require(pct <= 100, "Maximum discount is 100%.");
          d.put("staff_discount_pct", pct);
        }
        d.put("roles", roles);
      }
      case Store.INVENTORY -> {
        d.put("product_id", id("product_id"));
        d.put("warehouse_id", id("warehouse_id"));
        for (String k : List.of("qty_on_hand", "reorder_level")) d.put(k, integer(k, 0, 999999999));
      }
      case Store.CATEGORIES -> optionalId(d, "parent_category_id");
      case Store.SUPPLIERS -> {
        d.put("contact_email", must("contact_email"));
        readAddress();
      }
      case Store.WAREHOUSES -> {
        d.put("city", must("city"));
        readAddress();
      }
      case Store.REVIEWS -> {
        d.put("product_id", id("product_id"));
        d.put("customer_id", id("customer_id"));
        d.put("rating", integer("rating", 1, 5));
        d.put("reviewed_on", date("reviewed_on"));
        if (value("comments").isEmpty()) d.remove("comments");
        else d.put("comments", value("comments"));
      }
    }
  }

  void open() {
    build();
    dialog
        .getDialogPane()
        .lookupButton(save)
        .addEventFilter(
            ActionEvent.ACTION,
            e -> {
              try {
                read();
                store.validate(t, old, d);
              } catch (Exception ex) {
                e.consume();
                warning.setText(ex.getMessage());
              }
            });
    if (dialog.showAndWait().orElse(null) == save) app.commit(t, old, d);
  }
}
