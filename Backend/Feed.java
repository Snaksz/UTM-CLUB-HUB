
import java.io.IOException;
import java.sql.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.logging.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.json.*;

import javax.naming.Context;
import javax.naming.NamingException;

public class   Feed extends HttpServlet {
    /**
     * A list that holds all the posts currently loaded into the feed.
     * This collection is used to manage and display posts retrieved from the database
     * or dynamically added by the user.
     */
    private ArrayList<Post> posts;
    /**
     * Stores the timestamp of when posts were last loaded or updated in the feed.
     *
     * This field is used to manage and track the retrieval of posts, ensuring that
     * operations such as fetching or hiding posts can consider the most recent
     * timestamp when performing their tasks. It is updated during operations like
     * loading posts or hiding posts based on the provided criteria.
     */
    private String lastLoaded;

    /**
     * Constructor for the Feed class.
     * Initializes the Feed object with an empty list of posts and sets
     * the lastLoaded field to null.
     */
    public Feed() {
        this.posts = new ArrayList<>();
        this.lastLoaded = null;
    }

    /**
     * Handles HTTP GET requests to retrieve and display posts in JSON format.
     *
     * This method processes the request parameters to extract filtering criteria
     * such as post ID, user ID, and a limit for the number of posts to return.
     * It then fetches the relevant posts from the database, converts them into
     * JSON format, and writes the response back to the client. In case of a
     * database error, it logs the error and sends a 500 status code.
     *
     * @param request  The HttpServletRequest object containing the client's request data,
     *                 including request parameters such as "postId", "userId", and "limit".
     * @param response The HttpServletResponse object to send the JSON output or error
     *                 status back to the client.
     * @throws IOException If an input or output exception occurred when writing the response.
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String postIdParam = request.getParameter("postId");
        String userIdParam = request.getParameter("userId");
        String limitParam = request.getParameter("limit");

        int postId = postIdParam != null ? Integer.parseInt(postIdParam) : -1;
        int userId = userIdParam != null ? Integer.parseInt(userIdParam) : -1;
        int limit = limitParam != null ? Integer.parseInt(limitParam) : 10; // Default limit

        try (Connection db = DB.connectPublic()) {
            showPosts(db, postId, userId, limit);
            JSONArray jsonPosts = new JSONArray();
            for (Post post : posts) {
                JSONObject postJson = new JSONObject();
                postJson.put("postId", post.getPostId());
                postJson.put("userId", post.getOwnerId());
                postJson.put("content", post.getContent());
                postJson.put("createdAt", post.getTimePosted());
                jsonPosts.put(postJson);
            }
            response.setContentType("application/json");
            response.getWriter().write(jsonPosts.toString());
        } catch (NamingException | SQLException e) {
            ServletContext context = getServletContext();
            context.log("Error fetching posts:\n" + e.getMessage());
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Handles HTTP POST requests to hide posts from the feed.
     *
     * This method retrieves the post ID, user ID, and creation date from the request parameters,
     * establishes a connection to the database, and hides posts based on the specified criteria.
     * Sets the response status to 200 (OK) for a successful operation or 500 (Internal Server Error)
     * in case of a failure.
     *
     * @param request  The HttpServletRequest object containing client request information.
     * @param response The HttpServletResponse object used to return the response to the client.
     * @throws IOException If an input or output exception occurred while handling the request.
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String postIdParam = request.getParameter("postId");
        String userIdParam = request.getParameter("userId");
        String createdAt = request.getParameter("createdAt");

        int postId = postIdParam != null ? Integer.parseInt(postIdParam) : -1;
        int userId = userIdParam != null ? Integer.parseInt(userIdParam) : -1;

        try (Connection db = DB.connectPublic()) {
            hidePosts(db, postId, userId, createdAt);
            response.setStatus(HttpServletResponse.SC_OK); // OK
        } catch (NamingException | SQLException e) {
            ServletContext context = getServletContext();
            context.log("Error hiding posts:\n" + e.getMessage());
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Fetches and displays posts from the database based on the given post ID, user ID, and limit.
     * Posts are filtered by specific parameters and ordered by creation date in descending order.
     * Updates the last loaded timestamp based on the fetched data.
     *
     * @param db      The database connection to be used for querying posts.
     * @param postId  The ID of the post to filter. Use -1 to fetch posts without filtering by post ID.
     * @param userId  The ID of the user to filter. Use -1 to fetch posts without filtering by user ID.
     * @param limit   The maximum number of posts to fetch.
     */
    public void showPosts(Connection db, int postId, int userId, int limit) {
        String query = "SELECT * FROM posts WHERE "
                + "(post_id = ? OR ? = -1) AND "
                + "(user_id = ? OR ? = -1) "
                + (lastLoaded != null ? "AND created_at < ? " : "")
                + "ORDER BY created_at DESC LIMIT ?";

        try (PreparedStatement statement = db.prepareStatement(query)) {
            statement.setInt(1, postId);
            statement.setInt(2, postId);
            statement.setInt(3, userId);
            statement.setInt(4, userId);

            int parameterIndex = 5;

            if (lastLoaded != null) {
                statement.setTimestamp(parameterIndex++, Timestamp.valueOf(lastLoaded));
            }

            statement.setInt(parameterIndex, limit);
            ResultSet rs = statement.executeQuery();
            String fetchedCreatedAt = null;

            posts.clear();
            while (rs.next()) {
                int fetchedPostId = rs.getInt("post_id");
                int fetchedUserId = rs.getInt("user_id");
                String fetchedContent = rs.getString("content");
                String fetchedCreatedAtString = rs.getTimestamp("created_at").toString();
                fetchedCreatedAt = fetchedCreatedAtString;

                addPost(fetchedPostId, fetchedUserId, fetchedContent, "", fetchedCreatedAt);
            }

            if (fetchedCreatedAt != null) {
                this.lastLoaded = fetchedCreatedAt;
            }

        } catch (SQLException e) {
            Logger.getLogger(Feed.class.getName()).log(Level.SEVERE, "Error fetching posts", e);
        }
    }

    /**
     * Hides posts from the feed based on the specified post ID or user ID.
     * Optionally updates the last loaded timestamp if provided.
     *
     * @param db        The database connection to perform operations related to posts.
     * @param postId    The ID of the post to be hidden. Pass -1 to skip filtering by post ID.
     * @param userId    The ID of the user whose posts are to be hidden. Pass -1 to skip filtering by user ID.
     * @param createdAt The timestamp indicating the last loaded time. If provided, it updates the lastLoaded field.
     */
    public void hidePosts(Connection db, int postId, int userId, String createdAt) {
        if (createdAt != null && !createdAt.isEmpty()) {
            this.lastLoaded = createdAt;
        }

        ArrayList<Post> postsToRemove = new ArrayList<>();
        for (Post post : this.posts) {
            if (post.getPostId() == postId || post.getOwnerId() == userId) {
                postsToRemove.add(post);
            }
        }

        this.posts.removeAll(postsToRemove);
    }

    /* Formerly from DB.java
    // Updated Add Post Method
    public int addPost(int userId, String content, String imageUrls, String createdAt, Connection connection) {
        // Explicitly casting the created_at string to a timestamp
        var sql = "INSERT INTO posts(user_id, content, image_urls, created_at) "
                + "VALUES (?, ?, string_to_array(?, ','), CAST(? AS TIMESTAMP))";

        try (var pstmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setInt(1, userId);
            pstmt.setString(2, content);
            pstmt.setString(3, imageUrls);  // Expecting comma-separated URLs as input
            pstmt.setString(4, createdAt);  // This will be casted to a TIMESTAMP

            int insertedRow = pstmt.executeUpdate();
            if (insertedRow > 0) {
                try (var rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        return rs.getInt(1); // Return generated post_id
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Error inserting post: " + e.getMessage());
        }
        return -1;
    }
    */

    /**
     * Adds a new post to the feed.
     *
     * @param postId    The unique identifier for the post.
     * @param userId    The unique identifier for the user who created the post.
     * @param content   The textual content of the post.
     * @param createdAt The timestamp indicating when the post was created.
     */
    public void addPost(int postId, int userId, String content, String URL, String createdAt) {
        Post newPost = new Post(postId, userId, content, URL, Timestamp.valueOf(createdAt).toLocalDateTime(), Timestamp.valueOf(createdAt).toLocalDateTime());
        this.posts.add(newPost);
    }
}

