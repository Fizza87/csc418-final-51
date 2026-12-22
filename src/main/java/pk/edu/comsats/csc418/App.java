package pk.edu.comsats.csc418;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicLong;

public class App {

    private static final Calculator CALC = new Calculator();
    private static final Map<String, AtomicLong> REQUESTS = new TreeMap<>();

    public static int score(int x) {
        return x * 8 + 12;
    }

    public static void main(String[] args) throws IOException {
        String regNo = System.getenv().getOrDefault("REG_NO", "unknown");

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/", ex -> send(ex, "/", 200,
                "ShopCalc - RegNo: " + regNo + "\n"));
        server.createContext("/health", ex -> send(ex, "/health", 200, "OK\n"));
        server.createContext("/add", ex -> calc(ex, "add"));
        server.createContext("/subtract", ex -> calc(ex, "subtract"));
        server.createContext("/multiply", ex -> calc(ex, "multiply"));
        server.createContext("/divide", ex -> calc(ex, "divide"));
        server.createContext("/metrics", App::metrics);
        server.createContext("/score", App::scoreEndpoint);

        server.start();
        System.out.println("ShopCalc running on port 8080");
    }

    private static void scoreEndpoint(HttpExchange ex) throws IOException {
        try {
            Map<String, String> q = query(ex.getRequestURI().getRawQuery());
            String rawX = q.get("x");
            if (rawX == null || rawX.isBlank()) {
                send(ex, "/score", 400, "Error: missing query parameter x\n");
                return;
            }
            int x = Integer.parseInt(rawX);
            send(ex, "/score", 200, score(x) + "\n");
        } catch (NumberFormatException e) {
            send(ex, "/score", 400, "Error: x must be an integer\n");
        } catch (RuntimeException e) {
            send(ex, "/score", 400, "Error: " + e.getMessage() + "\n");
        }
    }

    private static void calc(HttpExchange ex, String op) throws IOException {
        String path = "/" + op;
        try {
            Map<String, String> q = query(ex.getRequestURI().getRawQuery());
            int a = Integer.parseInt(q.get("a"));
            int b = Integer.parseInt(q.get("b"));
            int r = switch (op) {
                case "add" -> CALC.add(a, b);
                case "subtract" -> CALC.subtract(a, b);
                case "multiply" -> CALC.multiply(a, b);
                default -> CALC.divide(a, b);
            };
            send(ex, path, 200, r + "\n");
        } catch (RuntimeException e) {
            send(ex, path, 400, "Error: " + e.getMessage() + "\n");
        }
    }

    /** Prometheus text format: one counter per endpoint. */
    private static void metrics(HttpExchange ex) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("# HELP shopcalc_requests_total Requests handled by this replica.\n");
        sb.append("# TYPE shopcalc_requests_total counter\n");
        synchronized (REQUESTS) {
            for (Map.Entry<String, AtomicLong> e : REQUESTS.entrySet()) {
                sb.append("shopcalc_requests_total{endpoint=\"").append(e.getKey())
                  .append("\"} ").append(e.getValue().get()).append('\n');
            }
        }
        byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/plain; version=0.0.4");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    static Map<String, String> query(String raw) {
        Map<String, String> m = new HashMap<>();
        if (raw == null) {
            return m;
        }
        for (String pair : raw.split("&")) {
            String[] kv = pair.split("=", 2);
            m.put(kv[0], kv.length > 1 ? kv[1] : "");
        }
        return m;
    }

    static void send(HttpExchange ex, String endpoint, int code, String body) throws IOException {
        synchronized (REQUESTS) {
            REQUESTS.computeIfAbsent(endpoint, k -> new AtomicLong()).incrementAndGet();
        }
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }
}
```[cite: 1, 2, 3]

### 2. Update `src/test/java/pk/edu/comsats/csc418/CalculatorTest.java`
Isay edit karke 4 new `score` tests add karein (commit message: `Add JUnit tests for personal score formula`):

```java
package pk.edu.comsats.csc418;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class CalculatorTest {

    private final Calculator calc = new Calculator();

    @Test
    void addsTwoNumbers() {
        assertEquals(5, calc.add(2, 3));
    }

    @Test
    void subtractsTwoNumbers() {
        assertEquals(4, calc.subtract(9, 5));
    }

    @Test
    void multipliesTwoNumbers() {
        assertEquals(12, calc.multiply(3, 4));
    }

    @Test
    void dividesTwoNumbers() {
        assertEquals(3, calc.divide(10, 3));
    }

    @Test
    void divideByZeroThrows() {
        assertThrows(IllegalArgumentException.class, () -> calc.divide(1, 0));
    }

    @Test
    void scoreForZero() {
        assertEquals(12, App.score(0));
    }

    @Test
    void scoreForFive() {
        assertEquals(52, App.score(5));
    }

    @Test
    void scoreForTen() {
        assertEquals(92, App.score(10));
    }

    @Test
    void scoreForNegativeInput() {
        assertEquals(-4, App.score(-2));
    }
}
```[cite: 1, 2, 3]

### Screenshot for Step 2 (SS-2)
* Jab **EC2 / terminal** par `mvn test` chalayein to uska green output screenshot lein aur Word file mein **`SS-2`** mein paste karein (agar abhi EC2 par nahi hain to pehle ye 2 files GitHub par commit kar lein; `mvn test` ka SS EC2 setup ke foran baad lenge)[cite: 2, 3, 4, 8].

Dono files commit ho jayein to batayein — phir **Step 3 (Dockerfile — R2)** dete hain[cite: 3].
