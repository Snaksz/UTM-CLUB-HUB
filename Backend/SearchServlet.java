import java.io.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import javax.naming.NamingException;

@WebServlet("/SearchServlet")
public class SearchServlet extends HttpServlet {

    @Override
    public void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        response.setContentType("text/html");
        response.sendRedirect("/UTMClubHub/search");
    }

    @Override
    public void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        ServletContext context = getServletContext();

        try (BufferedReader reader = request.getReader()) {
            // Parse JSON input
            StringBuilder jsonBuilder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                jsonBuilder.append(line);
            }

            JSONObject inputJson = new JSONObject(jsonBuilder.toString());
            String username = inputJson.getString("inputValue");

            if (username == null || username.trim().isEmpty()) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().write("{\"error\": \"Username is required\"}");
                return;
            }

            try (Connection dbConnection = DB.connectPublic()) {
                int userId = getUserId(username, dbConnection);

                if (userId == -1) {
                    response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                    response.getWriter().write("{\"error\": \"User not found\"}");
                    return;
                }

                String postsJson = getPostsByUserId(userId, dbConnection, username);
                response.getWriter().write(postsJson);

            } catch (SQLException | NamingException e) {
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                context.log("SearchServlet: SQL Exception: " + e.getMessage());
            }
        } catch (Exception e) {
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        response.getWriter().write("{\"error\": \"An unexpected error occurred\"}");
        context.log("ERROR: I LOVE THIS LOG doPost" + e.getMessage());
        return;
    }
    }

    private int getUserId(String username, Connection dbConnection) throws SQLException {
        String query = "SELECT user_id FROM profiles WHERE username = ?";
        try (PreparedStatement stmt = dbConnection.prepareStatement(query)) {
            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt("user_id");
            }
        }
        return -1; // Return -1 if the user is not found
    }

    private String getPostsByUserId(int userId, Connection dbConnection, String username) throws SQLException {
        String query = "SELECT post_id, content, image_urls, created_at " +
                "FROM posts WHERE user_id = ? ORDER BY created_at DESC";

        List<JSONObject> posts = new ArrayList<>();

        try (PreparedStatement stmt = dbConnection.prepareStatement(query)) {
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                JSONObject post = new JSONObject();
                post.put("post_id", rs.getInt("post_id"));
                post.put("content", rs.getString("content"));
                post.put("image_urls", rs.getString("image_urls"));
                post.put("created_at", rs.getTimestamp("created_at").toString());
                post.put("username", username);
                posts.add(post);
            }
        }

        if (posts.isEmpty()) {
            JSONObject noPostsMessage = new JSONObject();
            noPostsMessage.put("post_id", 0);
            noPostsMessage.put("content", "This user has no posts.");
            noPostsMessage.put("image_urls", "");
            noPostsMessage.put("created_at", "");
            posts.add(noPostsMessage);
        }

        return posts.toString();
    }
}

