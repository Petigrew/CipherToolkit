import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.function.Function;

public class WebServer {

    private static final Path WEB_DIR = findWebDir();
    private static final String JSON = "application/json; charset=utf-8";

    public static void main(String[] args) throws IOException {
        // On a hosting platform the PORT variable is set and we listen on all interfaces.
        // On your own laptop we listen on port 8080, for this computer only.
        String hostedPort = System.getenv("PORT");
        int port = hostedPort != null ? Integer.parseInt(hostedPort) : 8080;
        InetSocketAddress address = hostedPort != null
            ? new InetSocketAddress(port)
            : new InetSocketAddress(InetAddress.getLoopbackAddress(), port);

        HttpServer server = HttpServer.create(address, 0);
        server.setExecutor(Executors.newFixedThreadPool(8));

        server.createContext("/api/crypt", ex -> api(ex, WebApi::crypt));
        server.createContext("/api/compare", ex -> api(ex, WebApi::compare));
        server.createContext("/api/attack", ex -> api(ex, WebApi::attack));
        server.createContext("/api/randomkey", WebServer::handleRandomKey);
        server.createContext("/", WebServer::handleStatic);

        server.start();
        System.out.println("Server running. Open http://localhost:" + port + " in your browser.");
        System.out.println("Serving pages from: " + WEB_DIR);
    }

    // Looks for the "web" folder in a few likely places.
    private static Path findWebDir() {
        Path[] candidates = {
            Paths.get("web"),
            Paths.get("..", "web"),
            Paths.get("src", "web")
        };
        for (Path p : candidates) {
            if (Files.isDirectory(p)) {
                return p.toAbsolutePath().normalize();
            }
        }
        return Paths.get("web").toAbsolutePath().normalize();
    }

    // ---------- API wrapper: reads the form, calls Java, sends JSON ----------

    private static void handleRandomKey(HttpExchange ex) throws IOException {
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        send(ex, 200, JSON, "{\"key\":" + quote(SubstitutionCipher.randomKey()) + "}");
    }

    private static void api(HttpExchange ex, Function<Map<String, String>, String> handler) throws IOException {
        if (!ex.getRequestMethod().equals("POST")) {
            send(ex, 405, JSON, "{\"error\":\"Use POST\"}");
            return;
        }
        ex.getResponseHeaders().set("Cache-Control", "no-store");      // answers are never reused
        try {
            send(ex, 200, JSON, handler.apply(readForm(ex)));
        } catch (IllegalArgumentException e) {
            send(ex, 400, JSON, "{\"error\":" + quote(e.getMessage()) + "}");
        } catch (RuntimeException e) {
            e.printStackTrace();
            send(ex, 500, JSON, "{\"error\":\"The server could not process that input.\"}");
        }
    }

    // ---------- Static files (HTML, CSS, JS, fonts) ----------

    private static void handleStatic(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/")) {
            path = "/index.html";
        }

        Path file;
        try {
            file = WEB_DIR.resolve(path.substring(1)).normalize();
            if (!Files.isRegularFile(file)) {
                file = WEB_DIR.resolve(path.substring(1) + ".html").normalize();   // /encrypt -> encrypt.html
            }
        } catch (InvalidPathException e) {
            send(ex, 404, "text/plain; charset=utf-8", "404 - page not found");
            return;
        }

        // Safety: never serve files outside the web folder.
        if (!file.startsWith(WEB_DIR) || !Files.isRegularFile(file)) {
            send(ex, 404, "text/plain; charset=utf-8", "404 - page not found");
            return;
        }

        String name = file.toString();
        ex.getResponseHeaders().set("Cache-Control",
            name.endsWith(".woff2") ? "public, max-age=86400" : "no-cache");
        send(ex, 200, contentType(name), Files.readAllBytes(file));
    }

    private static String contentType(String name) {
        if (name.endsWith(".html")) return "text/html; charset=utf-8";
        if (name.endsWith(".css"))  return "text/css; charset=utf-8";
        if (name.endsWith(".js"))   return "application/javascript; charset=utf-8";
        if (name.endsWith(".json")) return JSON;
        if (name.endsWith(".woff2")) return "font/woff2";
        if (name.endsWith(".svg"))  return "image/svg+xml";
        if (name.endsWith(".png"))  return "image/png";
        if (name.endsWith(".ico"))  return "image/x-icon";
        return "application/octet-stream";
    }

    // ---------- Helpers ----------

    // Reads a form body like "cipher=caesar&key=3&text=Hello" into a map.
    private static Map<String, String> readForm(HttpExchange ex) throws IOException {
        String body = new String(ex.getRequestBody().readNBytes(200_000), StandardCharsets.UTF_8);
        Map<String, String> map = new HashMap<>();

        for (String pair : body.split("&")) {
            if (pair.isEmpty()) {
                continue;
            }
            String[] kv = pair.split("=", 2);
            try {
                String name = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
                String value = kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "";
                map.put(name, value);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("The request could not be read.");
            }
        }
        return map;
    }

    // Wraps text in quotes and escapes special characters so it is valid JSON.
    static String quote(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n");  break;
                case '\r': sb.append("\\r");  break;
                case '\t': sb.append("\\t");  break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.append('"').toString();
    }

    private static void send(HttpExchange ex, int status, String type, byte[] data) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(status, data.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(data);
        }
    }

    private static void send(HttpExchange ex, int status, String type, String text) throws IOException {
        send(ex, status, type, text.getBytes(StandardCharsets.UTF_8));
    }
}
