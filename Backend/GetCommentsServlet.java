import java.io.*;
import java.sql.*;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import org.json.JSONArray;
import org.json.JSONObject;
import javax.naming.NamingException;

@WebServlet("/GetCommentsServlet")
public class GetCommentsServlet extends HttpServlet {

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
            JSONArray commentsArray = fetchCommentsForPost(postId, dbConnection);
            JSONObject responseJson = new JSONObject();
            responseJson.put("comments", commentsArray);
            response.getWriter().write(responseJson.toString());
        } catch (SQLException | NamingException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    private JSONArray fetchCommentsForPost(int postId, Connection dbConnection) throws SQLException {
        String query = "SELECT c.content, c.created_at, u.username " +
                "FROM comments c " +
                "JOIN profiles u ON c.user_id = u.user_id " +
                "WHERE c.post_id = ? AND c.redacted = false " +
                "ORDER BY c.created_at ASC";

        JSONArray commentsArray = new JSONArray();
        try (PreparedStatement stmt = dbConnection.prepareStatement(query)) {
            stmt.setInt(1, postId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                JSONObject comment = new JSONObject();
                comment.put("username", rs.getString("username"));
                comment.put("text", rs.getString("content"));
                comment.put("created_at", rs.getTimestamp("created_at").toString());
                commentsArray.put(comment);
            }
        }
        return commentsArray;
    }
}

