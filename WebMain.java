import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Web version of the Student Management System - zero dependencies.
 * Serves web/index.html and a small JSON API on top of the same StudentManager used by the console app.
 *
 *   GET    /                      -> the page
 *   GET    /api/students?sort=roll|name|total
 *   POST   /api/students          {"rollNo":7,"name":"...","branch":"...","phone":"...","marks":[a,b,c]}
 *   PUT    /api/students/7        same body, updates the student with roll number 7
 *   DELETE /api/students/7
 *   GET    /api/stats             {"count":..,"classAverage":..,"topper":{..}|null}
 *
 * Run:  javac *.java && java WebMain       -> http://localhost:8080   (or the PORT environment variable)
 */
public class WebMain {
    private static final Path DATA_FILE = Paths.get("data", "students.txt");
    private static final Path INDEX_HTML = Paths.get("web", "index.html");
    private static final StudentManager manager = new StudentManager();

    public static void main(String[] args) throws IOException {
        if (Files.exists(DATA_FILE)) {
            try {
                manager.load(DATA_FILE);
            } catch (IOException e) {
                System.out.println("Could not load " + DATA_FILE + ": " + e.getMessage());
            }
        }
        if (manager.size() == 0) seed();

        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        server.createContext("/", WebMain::pageIndex);
        server.createContext("/api/students", WebMain::studentsApi);
        server.createContext("/api/stats", WebMain::statsApi);
        server.start();
        System.out.println("Student Management System (web) listening on http://0.0.0.0:" + port);
    }

    // ------------------------------------------------------------------ handlers

    private static void pageIndex(HttpExchange ex) throws IOException {
        if (!"GET".equals(ex.getRequestMethod())) { send(ex, 405, "text/plain", "Method not allowed"); return; }
        if (!Files.exists(INDEX_HTML)) { send(ex, 500, "text/plain", "web/index.html not found"); return; }
        byte[] html = Files.readAllBytes(INDEX_HTML);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        ex.sendResponseHeaders(200, html.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(html); }
    }

    private static void studentsApi(HttpExchange ex) throws IOException {
        try {
            String method = ex.getRequestMethod();
            String path = ex.getRequestURI().getPath();          // /api/students  or  /api/students/7
            String[] parts = path.split("/");                    // ["", "api", "students", "7"?]

            if ("GET".equals(method)) {
                String sort = query(ex).getOrDefault("sort", "roll");
                send(ex, 200, "application/json", listJson(sort));
            } else if ("POST".equals(method) && parts.length == 3) {
                Map<?, ?> body = asObject(Json.parse(readBody(ex)));
                String error = validate(body);
                if (error != null) { send(ex, 400, "application/json", "{\"error\":" + Json.escape(error) + "}"); return; }
                Student s = new Student(Json.intOf(body.get("rollNo")), Json.str(body.get("name")),
                        Json.str(body.get("branch")), Json.str(body.get("phone")), marks(body));
                if (!manager.add(s)) { send(ex, 409, "application/json", "{\"error\":\"Roll number already exists\"}"); return; }
                persist();
                send(ex, 201, "application/json", studentJson(s));
            } else if (("PUT".equals(method) || "DELETE".equals(method)) && parts.length == 4) {
                int roll;
                try { roll = Integer.parseInt(parts[3]); }
                catch (NumberFormatException e) { send(ex, 400, "application/json", "{\"error\":\"Bad roll number\"}"); return; }
                if (manager.find(roll) == null) { send(ex, 404, "application/json", "{\"error\":\"Student not found\"}"); return; }
                if ("DELETE".equals(method)) {
                    manager.remove(roll);
                    persist();
                    send(ex, 200, "application/json", "{\"ok\":true}");
                } else {
                    Map<?, ?> body = asObject(Json.parse(readBody(ex)));
                    String error = validate(body);
                    if (error != null) { send(ex, 400, "application/json", "{\"error\":" + Json.escape(error) + "}"); return; }
                    manager.update(roll, Json.str(body.get("name")), Json.str(body.get("branch")),
                            Json.str(body.get("phone")), marks(body));
                    persist();
                    send(ex, 200, "application/json", studentJson(manager.find(roll)));
                }
            } else {
                send(ex, 405, "application/json", "{\"error\":\"Method not allowed\"}");
            }
        } catch (IllegalArgumentException e) {              // bad JSON / bad input
            send(ex, 400, "application/json", "{\"error\":" + Json.escape(e.getMessage()) + "}");
        } catch (Exception e) {
            send(ex, 500, "application/json", "{\"error\":\"Server error: " + Json.escape(String.valueOf(e.getMessage())) + "\"}");
        }
    }

    private static void statsApi(HttpExchange ex) throws IOException {
        Student t = manager.topper();
        String json = "{\"count\":" + manager.size()
                + ",\"classAverage\":" + manager.classAverage()
                + ",\"topper\":" + (t == null ? "null" : studentJson(t)) + "}";
        send(ex, 200, "application/json", json);
    }

    // ------------------------------------------------------------------ JSON building

    private static String listJson(String sort) {
        List<Student> list = new ArrayList<>(manager.all());
        switch (sort) {
            case "name":  list.sort(Comparator.comparing(Student::getName, String.CASE_INSENSITIVE_ORDER)); break;
            case "total": list.sort((a, b) -> Integer.compare(b.total(), a.total())); break;
            default:      list.sort(Comparator.comparingInt(Student::getRollNo));
        }
        StringBuilder sb = new StringBuilder("[");
        for (int k = 0; k < list.size(); k++) {
            if (k > 0) sb.append(',');
            sb.append(studentJson(list.get(k)));
        }
        return sb.append(']').toString();
    }

    private static String studentJson(Student s) {
        int[] m = s.getMarks();
        return "{\"rollNo\":" + s.getRollNo()
                + ",\"name\":" + Json.escape(s.getName())
                + ",\"branch\":" + Json.escape(s.getBranch())
                + ",\"phone\":" + Json.escape(s.getPhone())
                + ",\"marks\":[" + m[0] + "," + m[1] + "," + m[2] + "]"
                + ",\"total\":" + s.total()
                + ",\"average\":" + s.average()
                + ",\"grade\":" + Json.escape(s.grade())
                + "}";
    }

    /** Returns an error message, or null when the request body is a valid student. */
    private static String validate(Map<?, ?> b) {
        if (b.get("rollNo") == null) return "rollNo is required";
        if (!(b.get("rollNo") instanceof Number) || Json.intOf(b.get("rollNo")) <= 0) return "Roll number must be a positive number";
        String name = Json.str(b.get("name"));
        if (name.isEmpty() || name.contains(",")) return "Name cannot be empty or contain commas";
        String branch = Json.str(b.get("branch"));
        if (branch.isEmpty() || branch.contains(",")) return "Branch cannot be empty or contain commas";
        if (!Json.str(b.get("phone")).matches("\\d{10}")) return "Phone must be exactly 10 digits";
        if (!(b.get("marks") instanceof List) || ((List<?>) b.get("marks")).size() != 3) return "marks must be an array of 3 numbers";
        for (Object o : (List<?>) b.get("marks")) {
            if (!(o instanceof Number)) return "marks must be numbers";
            int v = Json.intOf(o);
            if (v < 0 || v > 100) return "Each mark must be between 0 and 100";
        }
        return null;
    }

    private static int[] marks(Map<?, ?> b) {
        List<?> m = (List<?>) b.get("marks");
        return new int[] { Json.intOf(m.get(0)), Json.intOf(m.get(1)), Json.intOf(m.get(2)) };
    }

    @SuppressWarnings("unchecked")
    private static Map<?, ?> asObject(Object o) {
        if (!(o instanceof Map)) throw new IllegalArgumentException("Request body must be a JSON object");
        return (Map<String, Object>) o;
    }

    // ------------------------------------------------------------------ helpers

    private static Map<String, String> query(HttpExchange ex) {
        Map<String, String> q = new HashMap<>();
        String raw = ex.getRequestURI().getRawQuery();
        if (raw == null) return q;
        for (String pair : raw.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) q.put(decode(pair.substring(0, eq)), decode(pair.substring(eq + 1)));
            else q.put(decode(pair), "");
        }
        return q;
    }

    private static String decode(String s) {
        try {
            return URLDecoder.decode(s, "UTF-8");
        } catch (java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException(e);          // UTF-8 is always available
        }
    }

    private static String readBody(HttpExchange ex) throws IOException {
        try (InputStream in = ex.getRequestBody()) {
            java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int n;
            while ((n = in.read(chunk)) > 0) buf.write(chunk, 0, n);
            return new String(buf.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static void send(HttpExchange ex, int code, String type, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", type + (type.startsWith("application/json") ? "; charset=utf-8" : ""));
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }

    private static void persist() {
        try {
            Files.createDirectories(DATA_FILE.getParent());
            manager.save(DATA_FILE);
        } catch (IOException e) {
            System.out.println("Could not save data: " + e.getMessage());
        }
    }

    private static void seed() {
        manager.add(new Student(1, "Amar",   "MCA", "9876543210", new int[]{78, 85, 92}));
        manager.add(new Student(2, "Divya",  "MCA", "9812345670", new int[]{65, 58, 70}));
        manager.add(new Student(3, "Rahul",  "MCA", "9900112233", new int[]{35, 40, 38}));
        manager.add(new Student(4, "Sneha",  "MCA", "9740012345", new int[]{80, 95, 70}));
        manager.add(new Student(5, "Vikram", "MCA", "9632109876", new int[]{55, 62, 48}));
        persist();
    }
}
