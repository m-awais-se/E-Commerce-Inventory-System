import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Properties;

final class DatabaseConfig {
  private DatabaseConfig() {}

  // Maven starts in Application. IntelliJ may also start at the repository root.
  static Path file() {
    Path root = Path.of("").toAbsolutePath();
    if (Files.isRegularFile(root.resolve("Application/pom.xml")))
      root = root.resolve("Application");
    return root.resolve("database.properties");
  }

  static Store open(boolean oracle) throws Exception {
    Path file = file();
    Properties config = new Properties();
    if (Files.exists(file)) {
      try (var input = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
        config.load(input);
      }
    }
    if (!oracle) {
      String uri =
          config
              .getProperty(
                  "mongodb.uri", "mongodb://127.0.0.1:27017/?serverSelectionTimeoutMS=4500")
              .strip();
      String name = config.getProperty("mongodb.database", "ecommerce_lab").strip();
      return new MongoDB(uri, name);
    }
    String url =
        config.getProperty("oracle.url", "jdbc:oracle:thin:@//localhost:1521/XEPDB1").strip();
    String username = config.getProperty("oracle.username", "ecommerce").strip();
    String pass = System.getenv("ORACLE_PASSWORD");
    if (pass == null || pass.isBlank()) pass = config.getProperty("oracle.password", "");
    Store.require(
        !username.equalsIgnoreCase("SYSTEM") && !username.equalsIgnoreCase("SYS"),
        "Use your local ecommerce project account.");
    Store.require(
        !pass.isBlank(),
        "Set oracle.password in " + file + " or set ORACLE_PASSWORD, then try again.");
    return new OracleDB(url, username, pass);
  }
}
