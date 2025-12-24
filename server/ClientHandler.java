import java.io.*;
import java.net.Socket;
import java.sql.*;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

public class ClientHandler extends Thread {

    private final Socket socket;

    // Update these based on your local MySQL setup
    private static final String DB_URL = "jdbc:mysql://localhost:3306/medicare_oman";
    private static final String DB_USER = "root";
    private static final String DB_PASS = ""; // put your password if set

    // Service base fees (OMR)
    private static final Map<String, Double> SERVICE_FEES = new HashMap<>();
    static {
        SERVICE_FEES.put("CONS100", 12.00);
        SERVICE_FEES.put("LAB210", 8.50);
        SERVICE_FEES.put("IMG330", 25.00);
        SERVICE_FEES.put("US400", 35.00);
        SERVICE_FEES.put("MRI700", 180.00);
    }

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        // Each client handled in its own thread
        try (
                DataInputStream dis = new DataInputStream(socket.getInputStream());
                DataOutputStream dos = new DataOutputStream(socket.getOutputStream())
        ) {
            // (ii) Accept data from client
            int patientId = dis.readInt();
            String visitDateStr = dis.readUTF();      // YYYY-MM-DD
            String patientType = dis.readUTF();       // Outpatient/Inpatient/Emergency
            String serviceCode = dis.readUTF();       // CONS100/LAB210/...

            // Validate server-side too
            LocalDate visitDate = LocalDate.parse(visitDateStr);

            // (iii) Connect to DB
            Class.forName("com.mysql.cj.jdbc.Driver");

            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {

                // (iv) retrieve insurance plan for patient
                Patient patient = getPatientById(conn, patientId);

                if (patient == null) {
                    // If patient not found, send error response
                    dos.writeBoolean(false);
                    dos.writeUTF("Patient ID not found in database.");
                    return;
                }

                String insurancePlan = patient.insurancePlan;

                // (v) Calculate bill
                double baseFee = getServiceFee(serviceCode);
                BillingResult result = calculateBill(baseFee, insurancePlan, patientType);

                // (vi) Insert into PatientBill table
                int billId = insertBill(conn, patientId, visitDate, result.finalAmount);

                // (vii) Send results back to client
                dos.writeBoolean(true); // success flag
                dos.writeInt(billId);

                // patient details
                dos.writeInt(patient.patientId);
                dos.writeUTF(patient.name);
                dos.writeInt(patient.age);
                dos.writeUTF(insurancePlan);

                // billing details
                dos.writeUTF(serviceCode);
                dos.writeDouble(baseFee);
                dos.writeDouble(result.discountOnBaseAmount);
                dos.writeDouble(result.perVisitDiscount);
                dos.writeDouble(result.extraChargeAmount);
                dos.writeDouble(result.finalAmount);

                dos.flush();

            } catch (SQLException ex) {
                dos.writeBoolean(false);
                dos.writeUTF("Database error: " + ex.getMessage());
            }

        } catch (Exception e) {
            System.out.println("Client handler error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            // (viii) Close socket
            try {
                socket.close();
            } catch (IOException ignored) {}
        }
    }

    // --- Helper: get service fee or throw error ---
    private double getServiceFee(String serviceCode) {
        Double fee = SERVICE_FEES.get(serviceCode);
        if (fee == null) {
            throw new IllegalArgumentException("Invalid service code: " + serviceCode);
        }
        return fee;
    }

    // --- (iv) Retrieve patient details and insurance plan from DB ---
    private Patient getPatientById(Connection conn, int patientId) throws SQLException {
        String sql = "SELECT patient_id, name, age, insurance_plan FROM patient WHERE patient_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Patient p = new Patient();
                    p.patientId = rs.getInt("patient_id");
                    p.name = rs.getString("name");
                    p.age = rs.getInt("age");
                    p.insurancePlan = rs.getString("insurance_plan");
                    return p;
                }
            }
        }
        return null;
    }

    // --- (v) Billing Calculation based on scenario tables ---
    private BillingResult calculateBill(double baseFee, String insurancePlan, String patientType) {

        // Insurance discount on base + per visit discount
        double discountPercent;
        double perVisitDiscount;

        switch (insurancePlan.toLowerCase()) {
            case "premium":
                discountPercent = 0.15;  // 15%
                perVisitDiscount = 5.00;
                break;
            case "standard":
                discountPercent = 0.10;  // 10%
                perVisitDiscount = 8.00;
                break;
            case "basic":
                discountPercent = 0.00;  // 0%
                perVisitDiscount = 10.00;
                break;
            default:
                throw new IllegalArgumentException("Invalid insurance plan: " + insurancePlan);
        }

        // Discount on base
        double discountOnBase = baseFee * discountPercent;

        // Discounted base amount after insurance discount AND per-visit discount
        double discountedAmount = baseFee - discountOnBase - perVisitDiscount;

        // Prevent negative billing
        if (discountedAmount < 0) discountedAmount = 0;

        // Patient type extra charge on discounted amount
        double extraPercent;
        switch (patientType.toLowerCase()) {
            case "outpatient":
                extraPercent = 0.00;
                break;
            case "inpatient":
                extraPercent = 0.05; // +5%
                break;
            case "emergency":
                extraPercent = 0.15; // +15%
                break;
            default:
                throw new IllegalArgumentException("Invalid patient type: " + patientType);
        }

        double extraCharge = discountedAmount * extraPercent;
        double finalAmount = discountedAmount + extraCharge;

        // Round to 2 decimals (money)
        finalAmount = Math.round(finalAmount * 100.0) / 100.0;
        extraCharge = Math.round(extraCharge * 100.0) / 100.0;
        discountOnBase = Math.round(discountOnBase * 100.0) / 100.0;

        BillingResult br = new BillingResult();
        br.discountOnBaseAmount = discountOnBase;
        br.perVisitDiscount = perVisitDiscount;
        br.extraChargeAmount = extraCharge;
        br.finalAmount = finalAmount;
        return br;
    }

    // --- (vi) Insert bill record into patientbill table ---
    private int insertBill(Connection conn, int patientId, LocalDate visitDate, double billAmount) throws SQLException {

        String sql = "INSERT INTO patientbill (patient_id, visit_date, bill_amount) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, patientId);
            ps.setDate(2, Date.valueOf(visitDate));
            ps.setDouble(3, billAmount);

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Inserting bill failed, no rows affected.");
            }

            // get generated bill_id
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        return -1; // if no key returned
    }

    // Simple class to hold patient record
    private static class Patient {
        int patientId;
        String name;
        int age;
        String insurancePlan;
    }

    // Simple class to hold billing computation results
    private static class BillingResult {
        double discountOnBaseAmount;
        double perVisitDiscount;
        double extraChargeAmount;
        double finalAmount;
    }
}
