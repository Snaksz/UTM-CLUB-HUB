import java.io.*;
import java.sql.*;
import java.time.LocalDateTime;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.json.JSONObject;
import javax.naming.NamingException;

@WebServlet("/NewPostServlet")
public class NewPostServlet extends HttpServlet {

    @Override
    public void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        HttpSession session = request.getSession(false);
        if (session == null) {
            response.sendRedirect("/UTMClubHub/login");
            return;
        }
        String username = (String) session.getAttribute("username");
        if (username == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        response.setContentType("text/html");
        response.sendRedirect("/UTMClubHub/new-post");
    }

    @Override
    public void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);
        if (session == null) {
            response.sendRedirect("/UTMClubHub/login");
            return;
        }
        String username = (String) session.getAttribute("username");
        if (username == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        try (BufferedReader reader = request.getReader()) {
            // Build the JSON input string
            StringBuilder jsonBuilder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                jsonBuilder.append(line);
            }
            JSONObject inputJson = new JSONObject(jsonBuilder.toString());
            String content = inputJson.getString("content");

            // Optional event attachment logic
            Integer[] eventIds;
            if (inputJson.has("event")) {
                JSONObject eventJson = inputJson.getJSONObject("event");
                String eventName = eventJson.getString("event_name");
                String clubName = eventJson.getString("club_name");
                String eventPlace = eventJson.getString("event_place");

                int eventId = -1;
                String eventQuery = "SELECT event_id FROM events WHERE event_name = ? AND club_name = ? AND event_place = ?";
                // Use a separate connection to query for the event
                try (Connection eventConnection = DB.connectPublic();
                     PreparedStatement eventStmt = eventConnection.prepareStatement(eventQuery)) {

                    eventStmt.setString(1, eventName);
                    eventStmt.setString(2, clubName);
                    eventStmt.setString(3, eventPlace);
                    ResultSet eventRs = eventStmt.executeQuery();
                    if (eventRs.next()) {
                        eventId = eventRs.getInt("event_id");
                    }
                }
                if (eventId != -1) {
                    eventIds = new Integer[]{ eventId };
                } else {
                    eventIds = new Integer[0];
                }
            } else {
                eventIds = new Integer[0];
            }

            // Create the new post with or without an attached event
            try (Connection dbConnection = DB.connectPublic()) {
                int userId = fetchUserIdByUsername(username, dbConnection);
                if (userId == -1) {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    response.getWriter().write("{\"error\": \"Invalid username\"}");
                    return;
                }
                // No images are attached in this example.
                String[] imageUrls = {};

                boolean postCreated = createNewPost(content, imageUrls, eventIds, userId, dbConnection);
                if (postCreated) {
                    JSONObject createdPost = new JSONObject();
                    createdPost.put("Post", "was successfully created");
                    response.getWriter().write(createdPost.toString());
                } else {
                    response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                    response.getWriter().write("{\"error\": \"Failed to create post\"}");
                }
            }
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"error\": \"An unexpected error occurred\"}");
            ServletContext context = getServletContext();
            context.log("ERROR: Exception in doPost - " + e.getMessage());
        }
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

    // Updated createNewPost method to accept eventIds as an additional parameter.
    public boolean createNewPost(String content, String[] imageUrls, Integer[] eventIds, int userId, Connection dbConnection) {
        String insertQuery = "INSERT INTO posts (content, image_urls, event_ids, created_at, user_id) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = dbConnection.prepareStatement(insertQuery)) {
            final java.sql.Array sqlImageArray = dbConnection.createArrayOf("varchar", imageUrls);
            final java.sql.Array sqlEventArray = dbConnection.createArrayOf("integer", eventIds);

            stmt.setString(1, content);                                   // Post content
            stmt.setArray(2, sqlImageArray);                              // Image URLs array
            stmt.setArray(3, sqlEventArray);                              // Event IDs array (may be empty)
            stmt.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now())); // Current timestamp
            stmt.setInt(5, userId);                                       // User ID

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            ServletContext context = getServletContext();
            context.log("ERROR: Exception in createNewPost - " + e.getMessage());
            return false;
        }
    }
}
