
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;

public class ElectricityBillServer {

    public static void main(String[] args) throws Exception {

       int port = Integer.parseInt(
    System.getenv().getOrDefault("PORT", "8080")
);

HttpServer server = HttpServer.create(
    new InetSocketAddress("0.0.0.0", port), 0
);

        // Website pages
        server.createContext("/", exchange -> {

            if (!exchange.getRequestMethod().equals("GET")) {
                send(exchange, 405, "Method Not Allowed");
                return;
            }

            String path = exchange.getRequestURI().getPath();

            if (path.equals("/")) {
                path = "/index.html";
            }

            if (!path.matches("/(index\\.html|style\\.css|script\\.js)")) {
                send(exchange, 404, "Page Not Found");
                return;
            }

            Path file = Paths.get("public", path.substring(1));

            if (!Files.exists(file)) {
                send(exchange, 404, "File Not Found");
                return;
            }

            String type = path.endsWith(".css")
                ? "text/css"
                : path.endsWith(".js")
                ? "application/javascript"
                : "text/html";

            exchange.getResponseHeaders().set(
                "Content-Type", type + "; charset=UTF-8"
            );

            byte[] data = Files.readAllBytes(file);

            exchange.sendResponseHeaders(200, data.length);

            try (OutputStream out = exchange.getResponseBody()) {
                out.write(data);
            }

        });

        // Bill generation
        server.createContext("/generate", exchange -> {

            if (!exchange.getRequestMethod().equals("POST")) {
                send(exchange, 405, "Method Not Allowed");
                return;
            }

            try {

                String body = new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
                );

                Map<String, String> data = new HashMap<>();

                for (String pair : body.split("&")) {

                    String[] parts = pair.split("=", 2);

                    if (parts.length == 2) {

                        data.put(
                            URLDecoder.decode(parts[0], "UTF-8"),
                            URLDecoder.decode(parts[1], "UTF-8")
                        );

                    }
                }

                String id = data.getOrDefault("consumerId", "");
                String name = data.getOrDefault("name", "");
                String address = data.getOrDefault("address", "");

                int previous = Integer.parseInt(
                    data.get("previousReading")
                );

                int current = Integer.parseInt(
                    data.get("currentReading")
                );

                if (id.isBlank() || name.isBlank()
                    || address.isBlank() || previous < 0
                    || current < previous) {

                    throw new IllegalArgumentException();
                }

                int units = current - previous;

                double total = BillCalculator.calculateBill(units);

                String billNo = "EB" + System.currentTimeMillis();

                String date = LocalDateTime.now().toString();

                // Save bill details
                Path folder = Paths.get("bills");

                Files.createDirectories(folder);

                Path csv = folder.resolve("bills.csv");

                if (!Files.exists(csv)) {

                    Files.writeString(
                        csv,
                        "Bill No,Date,Consumer ID,Name,Address,Units,Amount\n",
                        StandardCharsets.UTF_8
                    );

                }

                String csvRow = String.join(",",
                    csvValue(billNo),
                    csvValue(date),
                    csvValue(id),
                    csvValue(name),
                    csvValue(address),
                    String.valueOf(units),
                    String.valueOf(total)
                ) + "\n";

                Files.writeString(
                    csv,
                    csvRow,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.APPEND
                );

                // Generate bill receipt
                String html = """
                    <!DOCTYPE html>
                    <html>
                    <head>
                    <title>Electricity Bill</title>
                    <link rel="stylesheet" href="/style.css">
                    </head>

                    <body>

                    <section class="form-section">

                    <h2>ElectroBill - Bill Receipt</h2>

                    <p><b>Bill Number:</b> %s</p>
                    <p><b>Date:</b> %s</p>

                    <hr>

                    <p><b>Consumer ID:</b> %s</p>
                    <p><b>Consumer Name:</b> %s</p>
                    <p><b>Address:</b> %s</p>

                    <hr>

                    <p><b>Previous Reading:</b> %d</p>
                    <p><b>Current Reading:</b> %d</p>
                    <p><b>Units Consumed:</b> %d</p>

                    <p><b>Energy Charges:</b> Rs. %.2f</p>
                    <p><b>Fixed Charges:</b> Rs. 50.00</p>

                    <h2>Total Amount: Rs. %.2f</h2>

                    <button onclick="window.print()">
                        Print Bill
                    </button>

                    <p><a href="/">Back to Home</a></p>

                    </section>

                    </body>
                    </html>
                    """.formatted(
                        escape(billNo),
                        escape(date),
                        escape(id),
                        escape(name),
                        escape(address),
                        previous,
                        current,
                        units,
                        total - 50,
                        total
                    );

                send(exchange, 200, html);

            }

            catch (Exception e) {

                send(exchange, 400,
                    "<h2>Invalid information entered.</h2>"
                    + "<p>Please check your details and readings.</p>"
                    + "<a href='/'>Go Back</a>");

            }

        });

        server.start();

        System.out.println(
            "Electricity Bill Server started at http://localhost:8080"
        );

    }

    private static String csvValue(String value) {

        return "\"" + value.replace("\"", "\"\"") + "\"";

    }

    private static String escape(String value) {

        return value.replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("\"", "&quot;")
                    .replace("'", "&#39;");

    }

    private static void send(
        HttpExchange exchange,
        int status,
        String response
    ) throws IOException {

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
            "Content-Type", "text/html; charset=UTF-8"
        );

        exchange.sendResponseHeaders(status, bytes.length);

        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }

    }
}

