// A staff customer has both roles. Prices are rounded once per unit.
import java.math.*;

abstract class Person {
  final int id;

  Person(int id) {
    this.id = id;
  }
}

interface CustomerRole {
  default double price(double list) {
    return list;
  }
}

interface EmployeeRole {
  double discount();
}

class Customer extends Person implements CustomerRole {
  Customer(int id) {
    super(id);
  }
}

class Employee extends Person implements EmployeeRole {
  Employee(int id) {
    super(id);
  }

  public double discount() {
    return 0;
  }
}

class StaffCustomer extends Person implements CustomerRole, EmployeeRole {
  private final double percent;

  StaffCustomer(int id, double percent) {
    super(id);
    this.percent = percent;
  }

  public double discount() {
    return percent;
  }

  public double price(double list) {
    return BigDecimal.valueOf(list)
        .multiply(BigDecimal.valueOf(100).subtract(BigDecimal.valueOf(discount())))
        .movePointLeft(2)
        .setScale(2, RoundingMode.HALF_UP)
        .doubleValue();
  }
}
