import java.io.*;
import java.sql.*;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import javax.naming.NamingException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

@WebServlet("/FeedServlet")
public class FeedServlet extends HttpServlet {

    @Override
    public void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        HttpSession session = request.getSession(false);
        ServletContext context = getServletContext();

        if (session == null) {
            context.log("FeedServlet: No active session found. Redirecting to login.");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        String username = (String) session.getAttribute("username");
        if (username == null) {
            context.log("FeedServlet: Session exists but username attribute is missing. Redirecting to login.");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        context.log("FeedServlet: Active session found. Session ID: " + session.getId() + ", Username: " + username);

        response.setContentType("application/json");
        JSONObject responseJson = new JSONObject();
        responseJson.put("username", username);
        response.getWriter().write(responseJson.toString());
    }

    @Override
    public void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        HttpSession session = request.getSession(false);
        ServletContext context = getServletContext();

        if (session == null || session.getAttribute("username") == null) {
            context.log("FeedServlet: No valid session, redirecting to login.");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        String username = (String) session.getAttribute("username");
        context.log("FeedServlet: Fetching posts for user: " + username);

        String pageParam = request.getParameter("page");
        String sizeParam = request.getParameter("size");
        int pageNumber = pageParam != null ? Integer.parseInt(pageParam) : 1;
        int pageSize = sizeParam != null ? Integer.parseInt(sizeParam) : 10;

        try (Connection loginDB = DB.connectPublic()) {
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");

            String feedJson = fetchFeedViewed(loginDB, pageNumber, pageSize, username);
            response.getWriter().println(feedJson);
        } catch (SQLException | NamingException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            context.log("FeedServlet: SQL Exception: " + e.getMessage());
        }
    }

    private String fetchFeedViewed(Connection dbConnection, int pageNumber, int pageSize, String username) throws SQLException {
        int offset = (pageNumber - 1) * pageSize;

        // Get user_id once instead of using username multiple times
        String userIdQuery = "SELECT user_id FROM profiles WHERE username = ?";
        int userId = -1;

        try (PreparedStatement userStmt = dbConnection.prepareStatement(userIdQuery)) {
            userStmt.setString(1, username);
            ResultSet rs = userStmt.executeQuery();
            if (rs.next()) {
                userId = rs.getInt("user_id");
            }
        }

        if (userId == -1) {
            throw new SQLException("User ID not found for username: " + username);
        }

        // IMPORTANT NOTICE!!! THIS MAKES THE HIDE VIEWED POSTS FUNCTIONALITY POSSIBLE
        // Set to false to not hide the posts that are viewed!
        String feedQuery = "SELECT DISTINCT p.post_id, p.content, p.image_urls, p.created_at, u.username, " +
                "COUNT(DISTINCT l.like_id) AS like_count, " +
                "COUNT(DISTINCT c.comment_id) AS comment_count, " +
                "EXISTS(SELECT 1 FROM likes WHERE user_id = ? AND post_id = p.post_id) AS is_liked " +  // Use user_id
                "FROM posts p " +
                "JOIN profiles u ON p.user_id = u.user_id " +
                "LEFT JOIN likes l ON l.post_id = p.post_id " +
                "LEFT JOIN comments c ON c.post_id = p.post_id " +
                "WHERE p.post_id NOT IN (SELECT post_id FROM views WHERE user_id = ?) " +  // Use user_id
                "AND p.redacted = false " +
                "GROUP BY p.post_id, u.username " +
                "ORDER BY p.created_at DESC " +
                "LIMIT ? OFFSET ?";

        List<JSONObject> feedItems = new ArrayList<>();
        List<Integer> seenPostIds = new ArrayList<>();

        try (PreparedStatement stmt = dbConnection.prepareStatement(feedQuery)) {
            stmt.setInt(1, userId); // For is_liked
            stmt.setInt(2, userId); // For filtering viewed posts
            stmt.setInt(3, pageSize);
            stmt.setInt(4, offset);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                JSONObject item = new JSONObject();
                int postId = rs.getInt("post_id");
                item.put("post_id", postId);
                item.put("content", rs.getString("content"));
                item.put("image_urls", rs.getString("image_urls"));
                item.put("created_at", rs.getTimestamp("created_at").toString());
                item.put("username", rs.getString("username"));
                item.put("like_count", rs.getInt("like_count"));
                item.put("comment_count", rs.getInt("comment_count"));
                item.put("is_liked", rs.getBoolean("is_liked"));

                feedItems.add(item);
                seenPostIds.add(postId);
            }
        }

        if (!seenPostIds.isEmpty()) {
            markPostsAsViewed(dbConnection, userId, seenPostIds);
        }

        if (feedItems.isEmpty()) {
            return fetchFeed(dbConnection, pageNumber, pageSize, username);
        }

        return feedItems.toString();
    }

    private void markPostsAsViewed(Connection dbConnection, int userId, List<Integer> postIds) throws SQLException {
        if (postIds.isEmpty()) return; // No posts to mark

        String insertQuery = "INSERT INTO views (user_id, post_id) VALUES (?, ?) ON CONFLICT (user_id, post_id) DO NOTHING";
        try (PreparedStatement insertStmt = dbConnection.prepareStatement(insertQuery)) {
            for (int postId : postIds) {
                insertStmt.setInt(1, userId);
                insertStmt.setInt(2, postId);
                insertStmt.addBatch();
            }
            insertStmt.executeBatch();
        }
    }

    private String fetchFeed(Connection dbConnection, int pageNumber, int pageSize, String username) throws SQLException {
        int offset = (pageNumber - 1) * pageSize;
        String feedQuery = "SELECT DISTINCT p.post_id, p.content, p.image_urls, p.created_at, u.username, " +
                "COUNT(DISTINCT l.like_id) AS like_count, " +
                "COUNT(DISTINCT c.comment_id) AS comment_count, " +
                "EXISTS(SELECT 1 FROM likes l2 JOIN profiles u2 ON l2.user_id = u2.user_id WHERE l2.post_id = p.post_id AND u2.username = ?) AS is_liked " +
                "FROM posts p " +
                "JOIN profiles u ON p.user_id = u.user_id " +
                "LEFT JOIN likes l ON l.post_id = p.post_id " +
                "LEFT JOIN comments c ON c.post_id = p.post_id " +
                "WHERE p.redacted = false " +
                "GROUP BY p.post_id, u.username " +
                "ORDER BY p.created_at DESC " +
                "LIMIT ? OFFSET ?";

        List<JSONObject> feedItems = new ArrayList<>();

        try (PreparedStatement stmt = dbConnection.prepareStatement(feedQuery)) {
            stmt.setString(1, username); // Check if the user liked this post
            stmt.setInt(2, pageSize);
            stmt.setInt(3, offset);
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
                item.put("is_liked", rs.getBoolean("is_liked")); // Include user's like status
                feedItems.add(item);
            }
        }
        return feedItems.toString();
    }

}
