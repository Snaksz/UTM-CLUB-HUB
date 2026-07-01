import jakarta.mail.MessagingException;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import javax.naming.NamingException;

import org.json.JSONObject;
import org.json.JSONArray;

import jakarta.servlet.http.HttpSession;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;

import java.net.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@WebServlet("/RecommendedServlet")
public class RecommendedServlet extends HttpServlet {

    @Override
    public void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        ServletContext context = getServletContext();
        context.log("RecommendedServlet: Received GET request, redirecting to login.");
        response.setContentType("text/html");
        response.sendRedirect("/UTMClubHub/login");
    }

    @Override
    public void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        ServletContext context = getServletContext();
        context.log("RecommendedServlet: Received POST request");

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);
        if (session == null) {
            context.log("RecommendedServlet: No session found, returning 401");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        String username = (String) session.getAttribute("username");
        if (username == null) {
            context.log("RecommendedServlet: Username not found in session, returning 401");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        context.log("RecommendedServlet: Active session. Username: " + username);

        String jsonInput = "{}";
        int userId = -1;

        try (Connection dbConnection = DB.connectPublic()) {
            userId = fetchUserIdByUsername(username, dbConnection);
            jsonInput = String.format("{\"user_id\":%d}", userId);
            context.log("RecommendedServlet: Resolved userId = " + userId);
        } catch (Exception e) {
            context.log("RecommendedServlet: Error resolving userId - " + e.getMessage());
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"error\":\"An unexpected error occurred\"}");
            return;
        }

        // Call Python service
        StringBuilder result = new StringBuilder();
        try {
            URI uri = new URI("http://localhost:5000/process");
            URL url = uri.toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = jsonInput.getBytes("utf-8");
                os.write(input, 0, input.length);
            }

            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "utf-8"))) {
                String responseLine;
                while ((responseLine = br.readLine()) != null) {
                    result.append(responseLine.trim());
                }
            }

            context.log("RecommendedServlet: Raw FastAPI response: " + result);

        } catch (Exception e) {
            context.log("RecommendedServlet: Failed to connect to FastAPI - " + e.getMessage());
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"error\": \"Failed to connect to Python service\"}");
            return;
        }

        // Parse response
        List<Integer> recommendedPostIds = new ArrayList<>();
        try {
            JSONObject responseJson = new JSONObject(result.toString());
            JSONArray postIds = responseJson.getJSONArray("post_ids");
            for (int i = 0; i < postIds.length(); i++) {
                recommendedPostIds.add(postIds.getInt(i));
            }
            context.log("RecommendedServlet: Parsed recommended post IDs: " + recommendedPostIds);
        } catch (Exception e) {
            context.log("RecommendedServlet: Failed to parse FastAPI response - " + e.getMessage());
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"error\": \"Failed to parse Python response\"}");
            return;
        }

        // Fetch post details
        List<JSONObject> recommendedPosts = new ArrayList<>();
        try (Connection privateDB = DB.connectPublic()) {
            if (!recommendedPostIds.isEmpty()) {
                String placeholders = String.join(",", recommendedPostIds.stream().map(id -> "?").toArray(String[]::new));
                String query = "SELECT p.post_id, p.content, p.image_urls, p.created_at, u.username, " +
                        "COUNT(DISTINCT l.like_id) AS like_count, " +
                        "COUNT(DISTINCT c.comment_id) AS comment_count, " +
                        "EXISTS(SELECT 1 FROM likes WHERE user_id = ? AND post_id = p.post_id) AS is_liked " +
                        "FROM posts p " +
                        "JOIN profiles u ON p.user_id = u.user_id " +
                        "LEFT JOIN likes l ON l.post_id = p.post_id " +
                        "LEFT JOIN comments c ON c.post_id = p.post_id " +
                        "WHERE p.post_id IN (" + placeholders + ") AND p.redacted = false " +
                        "GROUP BY p.post_id, u.username";

                try (PreparedStatement stmt = privateDB.prepareStatement(query)) {
                    stmt.setInt(1, userId); // For is_liked
                    int index = 2;
                    for (int postId : recommendedPostIds) {
                        stmt.setInt(index++, postId);
                    }

                    ResultSet rs = stmt.executeQuery();
                    while (rs.next()) {
                        JSONObject item = new JSONObject();
                        item.put("post_id", rs.getInt("post_id"));
                        item.put("content", rs.getString("content"));
                        item.put("image_urls", rs.getString("image_urls"));
                        item.put("created_at", rs.getTimestamp("created_at").toString());
                        item.put("username", rs.getString("username"));
                        item.put("like_count", rs.getInt("like_count"));
                        item.put("comment_count", rs.getInt("comment_count"));
                        item.put("is_liked", rs.getBoolean("is_liked"));
                        recommendedPosts.add(item);
                    }
                    context.log("RecommendedServlet: Retrieved " + recommendedPosts.size() + " post details from DB.");
                }
            }
        } catch (SQLException | NamingException e) {
            context.log("RecommendedServlet: DB error when fetching post details - " + e.getMessage());
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"error\": \"Failed to fetch recommended post details\"}");
            return;
        }

        // Final response
        context.log("RecommendedServlet: Returning final JSON.");
        response.getWriter().println(recommendedPosts.toString());
    }

    private int fetchUserIdByUsername(String username, Connection dbConnection) throws SQLException {
        String query = "SELECT user_id FROM profiles WHERE username = ?";
        try (PreparedStatement stmt = dbConnection.prepareStatement(query)) {
            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("user_id");
            }
        }
        return -1; // Username not found
    }
}
