import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.net.InetSocketAddress;
import java.sql.*;
import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;
import java.util.Properties;

public class TodoServer {

    private static Connection connect() throws Exception {
        Properties p = new Properties();
        p.load(new FileInputStream("db.properties"));
        return DriverManager.getConnection(p.getProperty("db.url"),
                                           p.getProperty("db.user"),
                                           p.getProperty("db.password"));
    }

    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/tasks", TodoServer::handleTasks);
        server.createContext("/add", TodoServer::handleAdd);
        server.createContext("/delete", TodoServer::handleDelete);
        server.start();
        System.out.println("Server running on http://localhost:8080");
    }

    private static void handleTasks(HttpExchange ex) throws IOException {
        try (Connection con = connect()) {
            ResultSet rs = con.createStatement().executeQuery("SELECT * FROM tasks ORDER BY id DESC");
            JSONArray arr = new JSONArray();
            while (rs.next()) {
                JSONObject obj = new JSONObject();
                obj.put("id", rs.getInt("id"));
                obj.put("title", rs.getString("title"));
                obj.put("completed", rs.getBoolean("completed"));
                arr.put(obj);
            }
            sendJson(ex, arr.toString());
        } catch (Exception e) {
            e.printStackTrace();
            sendError(ex, e.getMessage());
        }
    }

    private static void handleAdd(HttpExchange ex) throws IOException {
        try (Connection con = connect()) {
            String body = new BufferedReader(new InputStreamReader(ex.getRequestBody()))
                    .lines().collect(Collectors.joining());
            JSONObject obj = new JSONObject(body);
            String title = obj.getString("title");

            PreparedStatement ps = con.prepareStatement("INSERT INTO tasks(title) VALUES(?)");
            ps.setString(1, title);
            ps.executeUpdate();

            sendJson(ex, "{\"status\":\"ok\"}");
        } catch (Exception e) {
            e.printStackTrace();
            sendError(ex, e.getMessage());
        }
    }

    private static void handleDelete(HttpExchange ex) throws IOException {
        try (Connection con = connect()) {
            String query = ex.getRequestURI().getQuery(); // e.g. ?id=5
            int id = Integer.parseInt(query.split("=")[1]);
            PreparedStatement ps = con.prepareStatement("DELETE FROM tasks WHERE id=?");
            ps.setInt(1, id);
            ps.executeUpdate();
            sendJson(ex, "{\"deleted\":true}");
        } catch (Exception e) {
            e.printStackTrace();
            sendError(ex, e.getMessage());
        }
    }

    private static void sendJson(HttpExchange ex, String json) throws IOException {
        ex.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
        ex.sendResponseHeaders(200, json.getBytes(StandardCharsets.UTF_8).length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(json.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static void sendError(HttpExchange ex, String msg) throws IOException {
        String json = "{\"error\":\"" + msg + "\"}";
        ex.sendResponseHeaders(500, json.length());
        try (OutputStream os = ex.getResponseBody()) {
            os.write(json.getBytes());
        }
    }
}
