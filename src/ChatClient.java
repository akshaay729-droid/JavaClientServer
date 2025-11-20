import java.io.*;
import java.net.*;
import java.util.Scanner;

/**
 * ChatClient
 * Connects to the server, sends messages via console input,
 * and receives messages from the server on a separate thread.
 */
public class ChatClient {

    private static final String SERVER_ADDRESS = "127.0.0.1"; // Loopback address for local testing
    private static final int PORT = 9001; // Must match the server's port

    public static void main(String[] args) {
        try {
            // 1. Connect to the server
            Socket socket = new Socket(SERVER_ADDRESS, PORT);
            System.out.println("Connected to the chat server.");

            // Set up communication streams
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true); // Auto-flush enabled

            // Set up console scanner for user input
            Scanner scanner = new Scanner(System.in);

            // 2. Start the message receiving thread (listening to the server)
            Thread receiverThread = new Thread(() -> {
                try {
                    String serverResponse;
                    while ((serverResponse = in.readLine()) != null) {
                        if (serverResponse.startsWith("SUBMITNAME")) {
                            // Server is requesting a username
                            System.out.print("Enter your username: ");
                            String name = scanner.nextLine();
                            out.println(name); // Send the name to the server
                        } else {
                            // Print any other message received from the server
                            System.out.println(serverResponse);
                        }
                    }
                } catch (SocketException se) {
                    System.out.println("\n[Client] Server connection closed.");
                } catch (IOException e) {
                    System.err.println("Error receiving message: " + e.getMessage());
                } finally {
                    try { socket.close(); } catch (IOException e) {}
                }
            });
            receiverThread.start();

            // 3. Main loop for sending messages (user input)
            String userInput;
            // Wait for the server to ask for the name before accepting chat messages
            System.out.println("Waiting for server...");

            while (true) {
                // Read input from the console
                userInput = scanner.nextLine();

                // Send the input to the server
                out.println(userInput);

                // Check for local exit command
                if (userInput.equalsIgnoreCase("/quit")) {
                    break;
                }
            }

            // Clean up resources
            receiverThread.interrupt();
            scanner.close();
            socket.close();

        } catch (ConnectException e) {
            System.err.println("Could not connect to server. Ensure the server is running at " + SERVER_ADDRESS + ":" + PORT);
        } catch (IOException e) {
            System.err.println("A client network error occurred: " + e.getMessage());
        }
    }
}
