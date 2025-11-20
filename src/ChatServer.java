import java.io.*;
import java.net.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * ChatServer
 * Sets up a ServerSocket to listen for new client connections.
 * It uses a fixed thread pool and a ClientHandler thread for each connected user
 * to ensure non-blocking concurrent communication.
 */
public class ChatServer {

    // List to keep track of all connected client handlers (for broadcasting)
    private static final List<ClientHandler> handlers = new ArrayList<>();
    // Thread pool to manage client connections efficiently
    private static ExecutorService pool = Executors.newFixedThreadPool(10);
    private static final int PORT = 9001; // The port the server listens on

    public static void main(String[] args) throws IOException {
        System.out.println("Starting Chat Server on port " + PORT + "...");
        ServerSocket listener = new ServerSocket(PORT);

        try {
            // The server runs indefinitely, accepting new clients
            while (true) {
                // Waits for a client to connect (this is a blocking call)
                Socket clientSocket = listener.accept();
                System.out.println("[SERVER] New client connected: " + clientSocket.getInetAddress().getHostAddress());

                // Create a new handler for the client and submit it to the thread pool
                ClientHandler clientThread = new ClientHandler(clientSocket);
                handlers.add(clientThread); // Add the handler to the list for broadcasting
                pool.execute(clientThread);  // Start the thread for this client
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        } finally {
            // Close resources gracefully
            listener.close();
            pool.shutdown();
        }
    }

    /**
     * Broadcasts a message to all connected clients.
     * @param message The message to send.
     */
    public static void broadcast(String message) {
        // Synchronized block to ensure thread-safe modification of the handlers list
        synchronized (handlers) {
            for (ClientHandler handler : handlers) {
                // Send the message to every client
                if (handler != null) {
                    handler.sendMessage(message);
                }
            }
        }
    }

    /**
     * Removes a disconnected client handler from the shared list.
     * @param handler The handler to remove.
     */
    public static void removeHandler(ClientHandler handler) {
        synchronized (handlers) {
            handlers.remove(handler);
        }
        System.out.println("[SERVER] A client has disconnected. Current users: " + handlers.size());
    }

    /**
     * ClientHandler (Nested Class)
     * Handles the input/output stream for a single client in its own thread.
     */
    private static class ClientHandler implements Runnable {
        private Socket clientSocket;
        private BufferedReader in; // To read messages from the client
        private PrintWriter out;    // To send messages to the client
        private String userName;

        public ClientHandler(Socket socket) {
            this.clientSocket = socket;
        }

        @Override
        public void run() {
            try {
                // Set up input and output streams
                in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                out = new PrintWriter(clientSocket.getOutputStream(), true); // Auto-flush is true

                // 1. Ask the client for their username
                out.println("SUBMITNAME");
                userName = in.readLine();
                while (userName == null || userName.trim().isEmpty()) {
                    out.println("SUBMITNAME");
                    userName = in.readLine();
                }

                System.out.println("[SERVER] Name accepted: " + userName);
                // 2. Announce the new user to everyone
                broadcast(userName + " has joined the chat.");

                // 3. Main message loop
                String line;
                while ((line = in.readLine()) != null) {
                    // Check for exit command
                    if (line.equalsIgnoreCase("/quit")) {
                        break;
                    }
                    // Broadcast the received message
                    broadcast("[" + userName + "]: " + line);
                }

            } catch (IOException e) {
                // This usually means the client disconnected unexpectedly
                System.out.println("[SERVER] Connection lost for " + userName + ".");
            } finally {
                // Cleanup when the thread exits
                if (userName != null) {
                    broadcast(userName + " has left the chat.");
                }
                try {
                    clientSocket.close();
                } catch (IOException e) {
                    // Ignore, we are closing anyway
                }
                // Remove this handler from the server's list
                removeHandler(this);
            }
        }

        /**
         * Sends a message directly to this client's output stream.
         * @param message The message to send.
         */
        public void sendMessage(String message) {
            out.println(message);
        }
    }
}