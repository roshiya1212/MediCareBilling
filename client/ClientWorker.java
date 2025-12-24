import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.Socket;
import java.util.Scanner;

public class ClientWorker extends Thread {

    private final String host;
    private final int port;

    public ClientWorker(String host, int port) {
        this.host = host;
        this.port = port;
    }

    @Override
    public void run() {

        try (Scanner sc = new Scanner(System.in)) {

            // (iii) Accept user input with validation
            int patientId = InputValidator.readPatientId(sc);

            String visitDate = InputValidator.readVisitDate(sc); // YYYY-MM-DD

            String patientType = InputValidator.readPatientType(sc); // Outpatient/Inpatient/Emergency

            String serviceCode = InputValidator.readServiceCode(sc); // CONS100/LAB210/...

            // (ii) Request connection to server
            try (Socket socket = new Socket(host, port);
                 DataOutputStream dos = new DataOutputStream(socket.getOutputStream());
                 DataInputStream dis = new DataInputStream(socket.getInputStream())) {

                System.out.println("\nConnected to server: " + host + ":" + port);

                // (iii) Send data to server in EXACT order expected by server
                dos.writeInt(patientId);
                dos.writeUTF(visitDate);
                dos.writeUTF(patientType);
                dos.writeUTF(serviceCode);
                dos.flush();

                // (iv) Receive response
                boolean success = dis.readBoolean();

                if (!success) {
                    String errorMsg = dis.readUTF();
                    System.out.println("\n Server Response: " + errorMsg);
                    return;
                }

                // Read returned data (must match server send order)
                int billId = dis.readInt();

                int pid = dis.readInt();
                String name = dis.readUTF();
                int age = dis.readInt();
                String insurancePlan = dis.readUTF();

                String svc = dis.readUTF();
                double baseFee = dis.readDouble();
                double discountOnBase = dis.readDouble();
                double perVisitDiscount = dis.readDouble();
                double extraCharge = dis.readDouble();
                double finalAmount = dis.readDouble();

                // Display nicely
                printBill(billId, pid, name, age, insurancePlan, visitDate, patientType,
                        svc, baseFee, discountOnBase, perVisitDiscount, extraCharge, finalAmount);

                // (v) Close connection automatically via try-with-resources
                System.out.println("\n Connection closed successfully.");

            }

        } catch (Exception e) {
            System.out.println("\nClient error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void printBill(int billId, int patientId, String name, int age, String insurancePlan,
                           String visitDate, String patientType, String serviceCode,
                           double baseFee, double discountOnBase, double perVisitDiscount,
                           double extraCharge, double finalAmount) {

        System.out.println("\n==================== BILL RECEIPT ====================");
        System.out.println("Bill ID       : " + billId);
        System.out.println("Visit Date    : " + visitDate);
        System.out.println("Patient Type  : " + patientType);

        System.out.println("\n--- Patient Details ---");
        System.out.println("Patient ID    : " + patientId);
        System.out.println("Name          : " + name);
        System.out.println("Age           : " + age);
        System.out.println("Insurance Plan: " + insurancePlan);

        System.out.println("\n--- Service & Billing ---");
        System.out.printf("Service Code  : %s%n", serviceCode);
        System.out.printf("Base Fee (OMR): %.2f%n", baseFee);
        System.out.printf("Discount Base : %.2f%n", discountOnBase);
        System.out.printf("Per-Visit Disc: %.2f%n", perVisitDiscount);
        System.out.printf("Extra Charge  : %.2f%n", extraCharge);

        System.out.println("------------------------------------------------------");
        System.out.printf("FINAL AMOUNT (OMR): %.2f%n", finalAmount);
        System.out.println("======================================================");
    }
}
