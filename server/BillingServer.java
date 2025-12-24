import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class BillingServer {

    // Change port if you want (client must match this)
    private static final int PORT = 5000;

    public static void main(String[] args) {
        System.out.println("=== MediCare Billing Server Started ===");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Listening on port: " + PORT);

            // Server runs forever: accepts multiple clients
            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("Client connected: " + clientSocket.getInetAddress());

                // Task requirement: create a thread and start it
                ClientHandler handler = new ClientHandler(clientSocket);
                handler.start(); // starts run()
            }

        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
