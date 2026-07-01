import java.io.*;
import java.sql.*;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import javax.naming.NamingException;
import org.json.JSONObject;

@WebServlet("/LikeServlet")
public class LikeServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        ServletContext context = getServletContext();

        // Check if session exists and is valid
        if (session == null || session.getAttribute("username") == null) {
            context.log("LikeServlet: No valid session, redirecting to login.");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        String username = (String) session.getAttribute("username");

        // Parse the request body as JSON
        StringBuilder jsonBuilder = new StringBuilder();
        try (BufferedReader reader = request.getReader()) {
            String line;
            while ((line = reader.readLine()) != null) {
                jsonBuilder.append(line);
            }
        }

        // Convert request body to JSON object
        JSONObject jsonBody = new JSONObject(jsonBuilder.toString());
        String postIdParam = jsonBody.optString("post_id");
        boolean like = jsonBody.optBoolean("like", false); // Retrieve whether the like is being added or removed

        // Check if post_id is missing
        if (postIdParam == null) {
            context.log("LikeServlet: Missing post_id parameter.");
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        int postId;
        try {
            postId = Integer.parseInt(postIdParam); // Convert to integer
        } catch (NumberFormatException e) {
            context.log("LikeServlet: Invalid post_id format.");
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        try (Connection privateDB = DB.connectPublic()) {
            String userId = getUserIdFromUsername(privateDB, username);

            if (userId == null) {
                context.log("LikeServlet: Failed to retrieve user ID for username: " + username);
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                return;
            }

            // Ensure user_id is treated as an integer
            int userIdInt;
            try {
                userIdInt = Integer.parseInt(userId); // Convert to integer if it's not already
            } catch (NumberFormatException e) {
                context.log("LikeServlet: Invalid user_id format.");
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                return;
            }

            // Check if the user already liked the post
            boolean isLiked = isPostLiked(privateDB, userIdInt, postId);

            if (like && !isLiked) {
                // Add like
                addLike(privateDB, userIdInt, postId);
            } else if (!like && isLiked) {
                // Remove like
                removeLike(privateDB, userIdInt, postId);
            }

            // Return the updated like count
            JSONObject jsonResponse = new JSONObject();
            jsonResponse.put("status", like ? "liked" : "unliked");
            jsonResponse.put("like_count", getLikeCount(privateDB, postId));
            response.setContentType("application/json");
            response.getWriter().write(jsonResponse.toString());

        } catch (SQLException | NamingException e) {
            context.log("LikeServlet: Error processing like request: " + e.getMessage());
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    private String getUserIdFromUsername(Connection dbConnection, String username) throws SQLException {
        String query = "SELECT user_id FROM profiles WHERE username = ?";
        try (PreparedStatement stmt = dbConnection.prepareStatement(query)) {
            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getString("user_id");
            }
            return null;
        }
    }

    private boolean isPostLiked(Connection dbConnection, int userId, int postId) throws SQLException {
        String query = "SELECT 1 FROM likes WHERE user_id = ? AND post_id = ? AND comment_id = 1";
        try (PreparedStatement stmt = dbConnection.prepareStatement(query)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, postId);
            ResultSet rs = stmt.executeQuery();
            return rs.next();
        }
    }

    private void addLike(Connection dbConnection, int userId, int postId) throws SQLException {
        String query = "INSERT INTO likes (user_id, post_id, comment_id) VALUES (?, ?, 1)";
        try (PreparedStatement stmt = dbConnection.prepareStatement(query)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, postId);
            stmt.executeUpdate();
        }
    }

    private void removeLike(Connection dbConnection, int userId, int postId) throws SQLException {
        String query = "DELETE FROM likes WHERE user_id = ? AND post_id = ? AND comment_id = 1";
        try (PreparedStatement stmt = dbConnection.prepareStatement(query)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, postId);
            stmt.executeUpdate();
        }
    }

    private int getLikeCount(Connection dbConnection, int postId) throws SQLException {
        String query = "SELECT COUNT(*) FROM likes WHERE post_id = ?";
        try (PreparedStatement stmt = dbConnection.prepareStatement(query)) {
            stmt.setInt(1, postId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
            return 0;
        }
    }
}


