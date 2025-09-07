package web;

import java.net.ServerSocket;
import java.time.LocalDateTime;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import persistence.DataStorage;
import persistence.FileDataStorage;
import spark.Spark;
import static spark.Spark.before;
import static spark.Spark.delete;
import static spark.Spark.get;
import static spark.Spark.options;
import static spark.Spark.port;
import static spark.Spark.post;
import static spark.Spark.staticFiles;
import util.LocalDateTimeAdapter;

public class WebServer {
    private final DataStorage dataStorage;
    private final Gson gson;
    private final ATMService atmService;
    private int port;

    public WebServer() {
        this.dataStorage = new FileDataStorage();
        this.gson = new GsonBuilder()
                .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())
                .setPrettyPrinting()
                .create();
        this.atmService = new ATMService(dataStorage, gson);
        this.port = findAvailablePort();
    }

    public void start() {
        // Configure Spark with the available port
        port(this.port);
        staticFiles.location("/web");
        staticFiles.expireTime(600L);

        // Enable CORS
        enableCORS();

        // API routes
        setupRoutes();

        System.out.println("Web server started on http://localhost:" + this.port);
        System.out.println("API endpoints available at:");
        System.out.println("  - POST   http://localhost:" + this.port + "/api/login");
        System.out.println("  - POST   http://localhost:" + this.port + "/api/accounts");
        System.out.println("  - GET    http://localhost:" + this.port + "/api/accounts/:accountNumber/balance");
        System.out.println("  - POST   http://localhost:" + this.port + "/api/accounts/:accountNumber/deposit");
        System.out.println("  - POST   http://localhost:" + this.port + "/api/accounts/:accountNumber/withdraw");
        System.out.println("  - POST   http://localhost:" + this.port + "/api/accounts/:accountNumber/transfer");
        System.out.println("  - GET    http://localhost:" + this.port + "/api/admin/accounts");
        System.out.println("  - DELETE http://localhost:" + this.port + "/api/admin/accounts/:accountNumber");
    }

    private int findAvailablePort() {
        int[] portsToTry = {4567, 8080, 8081, 8082, 3000, 4568, 4569, 4570};
        
        for (int port : portsToTry) {
            if (isPortAvailable(port)) {
                return port;
            } else {
                System.out.println("Port " + port + " is already in use, trying next...");
            }
        }
        
        // If no ports are available, use a random port
        try (ServerSocket socket = new ServerSocket(0)) {
            int randomPort = socket.getLocalPort();
            System.out.println("All preferred ports busy, using random port: " + randomPort);
            return randomPort;
        } catch (Exception e) {
            throw new RuntimeException("Failed to find an available port", e);
        }
    }

    private boolean isPortAvailable(int port) {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            serverSocket.setReuseAddress(true);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void setupRoutes() {
        // Serve the main page
        get("/", (req, res) -> {
            res.redirect("/index.html");
            return null;
        });

        // Login endpoint
        post("/api/login", atmService::handleLogin, gson::toJson);

        // Create account endpoint
        post("/api/accounts", atmService::createAccount, gson::toJson);

        // Get account balance
        get("/api/accounts/:accountNumber/balance", atmService::getBalance, gson::toJson);

        // Deposit funds
        post("/api/accounts/:accountNumber/deposit", atmService::deposit, gson::toJson);

        // Withdraw funds
        post("/api/accounts/:accountNumber/withdraw", atmService::withdraw, gson::toJson);

        // Transfer funds
        post("/api/accounts/:accountNumber/transfer", atmService::transfer, gson::toJson);

        // Get all accounts (admin only)
        get("/api/admin/accounts", atmService::getAllAccounts, gson::toJson);

        // Delete account (admin only)
        delete("/api/admin/accounts/:accountNumber", atmService::deleteAccount, gson::toJson);

        // Health check endpoint
        get("/api/health", (req, res) -> {
            res.type("application/json");
            return "{\"status\":\"ok\", \"port\":" + this.port + "}";
        });
    }

    private void enableCORS() {
        options("/*", (request, response) -> {
            String accessControlRequestHeaders = request.headers("Access-Control-Request-Headers");
            if (accessControlRequestHeaders != null) {
                response.header("Access-Control-Allow-Headers", accessControlRequestHeaders);
            }

            String accessControlRequestMethod = request.headers("Access-Control-Request-Method");
            if (accessControlRequestMethod != null) {
                response.header("Access-Control-Allow-Methods", accessControlRequestMethod);
            }

            return "OK";
        });

        before((request, response) -> {
            response.header("Access-Control-Allow-Origin", "*");
            response.header("Access-Control-Request-Method", "GET,POST,PUT,DELETE,OPTIONS");
            response.header("Access-Control-Allow-Headers", "Origin, X-Requested-With, Content-Type, Accept, Authorization");
            response.type("application/json");
        });
    }

    public int getPort() {
        return this.port;
    }

    public static void main(String[] args) {
        WebServer server = new WebServer();
        server.start();
        
        // Add shutdown hook for graceful shutdown
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Shutting down web server...");
            Spark.stop();
        }));
    }
}