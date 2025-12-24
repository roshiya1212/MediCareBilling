public class BillingClient {

    private static final String SERVER_HOST = "127.0.0.1";
    private static final int SERVER_PORT = 5000;

    public static void main(String[] args) {
        System.out.println("=== MediCare Billing Client ===");

        // (vi) Instantiate thread object and start it
        ClientWorker worker = new ClientWorker(SERVER_HOST, SERVER_PORT);
        worker.start();  // starts run()

        // Optional: wait for thread to finish
        try {
            worker.join();
        } catch (InterruptedException e) {
            System.out.println("Client interrupted.");
        }

        System.out.println("Client ended.");
    }
}
