import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

public class InputValidator {

    public static int readPatientId(Scanner sc) {
        while (true) {
            System.out.print("Enter Patient ID (e.g., 101): ");
            String input = sc.nextLine().trim();

            try {
                int id = Integer.parseInt(input);
                if (id <= 0) {
                    System.out.println("Patient ID must be a positive number.");
                    continue;
                }
                return id;
            } catch (NumberFormatException e) {
                System.out.println("Invalid number. Try again.");
            }
        }
    }

    public static String readVisitDate(Scanner sc) {
        while (true) {
            System.out.print("Enter Visit Date (YYYY-MM-DD): ");
            String dateStr = sc.nextLine().trim();

            try {
                LocalDate.parse(dateStr); // validates format
                return dateStr;
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date format. Example: 2025-01-10");
            }
        }
    }

    public static String readPatientType(Scanner sc) {
        while (true) {
            System.out.print("Enter Patient Type (Outpatient/Inpatient/Emergency): ");
            String type = sc.nextLine().trim();

            if (type.equalsIgnoreCase("Outpatient") ||
                type.equalsIgnoreCase("Inpatient") ||
                type.equalsIgnoreCase("Emergency")) {
                return capitalize(type);
            }

            System.out.println("Invalid patient type. Choose only: Outpatient, Inpatient, Emergency.");
        }
    }

    public static String readServiceCode(Scanner sc) {
        while (true) {
            System.out.println("\nService Codes:");
            System.out.println("1) CONS100 - Consultation (General)");
            System.out.println("2) LAB210  - Lab Test");
            System.out.println("3) IMG330  - X-Ray");
            System.out.println("4) US400   - Ultrasound");
            System.out.println("5) MRI700  - MRI");
            System.out.print("Enter Service Code (e.g., CONS100): ");

            String code = sc.nextLine().trim().toUpperCase();

            if (code.equals("CONS100") || code.equals("LAB210") || code.equals("IMG330")
                    || code.equals("US400") || code.equals("MRI700")) {
                return code;
            }

            System.out.println("Invalid service code. Try again.");
        }
    }

    private static String capitalize(String text) {
        if (text == null || text.isEmpty()) return text;
        String lower = text.toLowerCase();
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}
