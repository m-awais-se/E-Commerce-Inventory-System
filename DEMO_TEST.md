# Stockroom | Demo Mode

## Run a fresh clone in IntelliJ IDEA

1. Accept the GitHub invitation if the repository is private. Use Code → HTTPS on GitHub and copy the URL. In IntelliJ use Project from Version Control and paste the URL. Already cloned? Pull main after saving your work.
2. Open Application/pom.xml as a project, or link it as Maven in the repository window. Confirm you have Application/src/main/java/DemoDB.java and Application/src/main/resources/demo-data.json.
3. In File → Project Structure → Project, select JDK 25. Use Download JDK if needed. Under Settings → Build Tools → Maven → Runner, set JRE to Project JDK (25). The IntelliJ runtime alone does not determine the project JDK.
4. Use bundled Maven. Reload Maven, allow dependency downloads and wait for sync. Open the Maven panel → stockroom → Plugins → javafx → javafx:run. Double-click the goal.
5. Choose Demo Mode. Look for “Demo · temporary” in the sidebar. No database installation, setup scripts, imports, properties file or passwords are needed. Do not choose Oracle or MongoDB for this test.

With a separate Maven installation, check that mvn -v reports Java 25, then run from the repository root:

    mvn -f Application/pom.xml javafx:run

## Test in five minutes

- Check the starting dashboard. Expect 6 customers, 10 products, 6 orders, 3 low-stock entries and PKR 362,000 delivered revenue.
- Add a physical product “Test mouse”, price 6,500, category Accessories, weight 0.15 kg, dimensions 12x7x4 cm. On a fresh start expect product ID 11. Search for it, update the price and refresh. Delete it while it is unreferenced.
- Place a pending order for Ali Khan, one Wireless Mouse from Islamabad Depot. Click Add item, then Place order. The invoice should be PKR 2,250 after the staff discount. Check that stock fell by one. Delete this order to restore stock.
- Try a quantity of 999 for the Wireless Mouse. Expect rejection with unchanged stock. Try adding a digital item without a warehouse.
- Check People, Reviews, Suppliers, Warehouses and Categories. Try an invalid review rating.
- Refresh and switch back to Demo Mode. Changes should remain for this session. Take screenshots before closing. Exit the application fully and relaunch to restore all sample data.

## Feedback

Send the commit ID (git rev-parse --short HEAD), JDK version, screen, steps, expected result, actual result and a cropped screenshot. No Git push is required. Demo Mode tests the interface and Java logic only. SQL, MQL, Oracle triggers and real database connections require separate integration tests.

If the selector has only two choices, check the branch and run the updated Maven project. If you see “release version 25 not supported”, select JDK 25 for Maven Runner. If demo-data.json is missing, check its exact name under src/main/resources and reload Maven.
