import java.util.ArrayList;
import java.util.Iterator;
import java.util.Scanner;

/*
 Utility Class using Collections
 Scenario: Patient Management (Menu Driven Program)
*/

public class UtilityClass {

    public static void main(String[] args) {

        // (i) Create object of utility class (ArrayList)
        ArrayList<String> patientList = new ArrayList<>();
        Scanner sc = new Scanner(System.in);

        int choice;

        do {
            System.out.println("\n===== PATIENT MANAGEMENT MENU =====");
            System.out.println("1. Add Patient");
            System.out.println("2. Display Patients");
            System.out.println("3. Remove Patient");
            System.out.println("4. Iterate Through Patients");
            System.out.println("5. Exit");
            System.out.print("Enter your choice: ");

            choice = sc.nextInt();
            sc.nextLine(); // clear buffer

            switch (choice) {

                // (ii) Add element using keyboard
                case 1:
                    System.out.print("Enter Patient Name: ");
                    String patientName = sc.nextLine();
                    patientList.add(patientName);
                    System.out.println("Patient added successfully.");
                    break;

                // (ii) Display elements
                case 2:
                    System.out.println("\nPatient List:");
                    if (patientList.isEmpty()) {
                        System.out.println("No patients available.");
                    } else {
                        System.out.println(patientList);
                    }
                    break;

                // (iii) Remove element
                case 3:
                    System.out.print("Enter Patient Name to Remove: ");
                    String removeName = sc.nextLine();

                    if (patientList.remove(removeName)) {
                        System.out.println("Patient removed successfully.");
                    } else {
                        System.out.println("Patient not found.");
                    }
                    break;

                // (iv) Iterate through utility class
                case 4:
                    System.out.println("\nIterating through patient list:");
                    Iterator<String> iterator = patientList.iterator();

                    if (!iterator.hasNext()) {
                        System.out.println("No patients to iterate.");
                    }

                    while (iterator.hasNext()) {
                        System.out.println("Patient: " + iterator.next());
                    }
                    break;

                case 5:
                    System.out.println("Exiting program...");
                    break;

                default:
                    System.out.println("Invalid choice. Try again.");
            }

        } while (choice != 5);

        sc.close();
    }
}
