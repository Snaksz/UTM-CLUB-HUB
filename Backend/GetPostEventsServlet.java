import java.io.*;
import java.sql.*;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import org.json.JSONArray;
import org.json.JSONObject;
import javax.naming.NamingException;

@WebServlet("/GetPostEventsServlet")
public class GetPostEventsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String postIdParam = request.getParameter("post_id");
        if (postIdParam == null) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("{\"error\": \"Missing post_id parameter\"}");
            return;
        }

        int postId;
        try {
            postId = Integer.parseInt(postIdParam);
        } catch (NumberFormatException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("{\"error\": \"Invalid post_id format\"}");
            return;
        }

        try (Connection dbConnection = DB.connectPublic()) {
            JSONArray eventsArray = fetchEventsForPost(postId, dbConnection);
            JSONObject responseJson = new JSONObject();
            responseJson.put("events", eventsArray);
            response.getWriter().write(responseJson.toString());
        } catch (SQLException | NamingException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    private JSONArray fetchEventsForPost(int postId, Connection dbConnection) throws SQLException {
        String query = "SELECT e.event_id, e.club_id, e.club_name, e.event_name, e.event_description, e.event_start, e.event_end, e.event_place, e.tags " +
                "FROM events e " +
                "JOIN posts p ON e.event_id = ANY(p.event_ids) " +
                "WHERE p.post_id = ?";

        JSONArray eventsArray = new JSONArray();
        try (PreparedStatement stmt = dbConnection.prepareStatement(query)) {
            stmt.setInt(1, postId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                JSONObject event = new JSONObject();
                event.put("event_id", rs.getInt("event_id"));
                event.put("club_id", rs.getInt("club_id"));
                event.put("club_name", rs.getString("club_name"));
                event.put("event_name", rs.getString("event_name"));
                event.put("event_description", rs.getString("event_description"));
                event.put("event_start", rs.getTimestamp("event_start").toString());
                event.put("event_end", rs.getTimestamp("event_end") != null ? rs.getTimestamp("event_end").toString() : null);
                event.put("event_place", rs.getString("event_place"));
                event.put("tags", rs.getArray("tags") != null ? rs.getArray("tags").toString() : "[]");
                eventsArray.put(event);
            }
        }
        return eventsArray;
    }
}
