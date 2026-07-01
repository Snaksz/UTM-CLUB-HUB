import javax.naming.NamingException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

public class Main {
    public static void main(String[] args) {
        // Sample posts data
        String[][] postsData = {
                {"Welcome to UTM Club Hub!", "https://example.com/image1.jpg,https://example.com/image2.jpg", "1"},
                {"Join us for our next event this Friday!", "", "2"},
                {"Check out our latest blog post about student activities.", "https://example.com/image3.jpg", "1"},
                {"Don't miss our workshop on web development this Saturday.", "", "3"}
        };

        try (Connection dbConnection = DB.connectPrivate()) {
            // Loop through the posts data and create each post
            for (String[] postData : postsData) {
                String content = postData[0];
                String imageUrls = postData[1];
                int userId = Integer.parseInt(postData[2]);

                // Call the function to create a new post
                boolean success = createNewPost(content, imageUrls, userId, dbConnection);

                if (success) {
                    System.out.println("Post created successfully: " + content);
                } else {
                    System.out.println("Error creating post: " + content);
                }
            }
        } catch (SQLException | NamingException e) {
            System.err.println("Database connection error: " + e.getMessage());
        }
    }

    public static boolean createNewPost(String content, String imageUrls, int userId, Connection dbConnection) throws SQLException {
        String insertQuery = "INSERT INTO posts (content, image_urls, created_at, user_id) VALUES (?, ?, ?, ?)";

        try (PreparedStatement stmt = dbConnection.prepareStatement(insertQuery)) {
            // Set parameters
            stmt.setString(1, content);          // Post content
            stmt.setString(2, imageUrls);        // Image URLs (could be a comma-separated list or JSON)
            stmt.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now())); // Current timestamp
            stmt.setInt(4, userId);              // User ID (ID of the user who is creating the post)

            // Execute the insert query
            int rowsAffected = stmt.executeUpdate();

            return rowsAffected > 0; // Return true if the post was successfully inserted
        } catch (SQLException e) {
            // Log and rethrow if needed
            throw new SQLException("Error creating post: " + e.getMessage(), e);
        }
    }
}

