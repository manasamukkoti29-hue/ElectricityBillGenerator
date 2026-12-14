
public class BillCalculator {

    public static double calculateBill(int units) {

        double amount = 0;

        if (units <= 100) {

            amount = units * 3;

        }

        else if (units <= 200) {

            amount = (100 * 3) + (units - 100) * 5;

        }

        else {

            amount = (100 * 3) +
                     (100 * 5) +
                     (units - 200) * 7;

        }

        return amount + 50;
    }

    public static void main(String[] args) {

        int units = 150;

        double bill = calculateBill(units);

        System.out.println("Units Consumed: " + units);

        System.out.println("Total Electricity Bill: Rs. " + bill);

    }
}
