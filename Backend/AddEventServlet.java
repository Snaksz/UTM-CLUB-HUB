import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import javax.naming.NamingException;
import java.io.IOException;
import java.sql.*;
import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;

@WebServlet("/AddEventServlet")
public class AddEventServlet extends HttpServlet {
    private String clubName, eventName, eventDescription, eventPlace;
    private Timestamp eventStart, eventEnd;
    private JSONArray tags;

    private boolean parseParams(HttpServletRequest request, HttpServletResponse response, ServletOutputStream stdout) throws IOException {
        String jsonString = request.getParameter("params");
        if (jsonString == null) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            stdout.println("{\"message\":\"Params missing\"}");
            return false;
        }

        JSONObject json = new JSONObject(jsonString);

        try {
            eventName = json.getString("event_name");
            eventDescription = json.getString("event_description");
            eventPlace = json.getString("event_place");
            tags = json.optJSONArray("tags");

            String eventStartString = json.getString("event_start");
            String eventEndString = json.getString("event_end");

            System.out.println("📢 Received event_start: " + eventStartString);
            System.out.println("📢 Received event_end: " + eventEndString);

            DateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            format.setLenient(false);

            eventStart = new Timestamp(format.parse(eventStartString).getTime());
            eventEnd = new Timestamp(format.parse(eventEndString).getTime());
        } catch (JSONException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            stdout.println("{\"message\":\"JSON parsing error: " + e.getMessage() + "\"}" );
            return false;
        } catch (ParseException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            stdout.println("{\"message\":\"Date format error\", \"received_start\":\"" + json.getString("event_start") + "\", \"received_end\":\"" + json.getString("event_end") + "\"}");
            return false;
        }
        return true;
    }

    @Override
    public void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        response.setContentType("application/json");
        ServletOutputStream stdout = response.getOutputStream();
        ServletContext context = getServletContext();

        HttpSession session = request.getSession(false);
        String username;
        if (session == null || (username = (String) session.getAttribute("username")) == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            stdout.println("{\"message\":\"User not logged in\"}");
            return;
        }

        try {
            if (!Authenticator.isClub(username)) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                stdout.println("{\"message\":\"User not a club\"}");
                return;
            }
        } catch (SQLException | NamingException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            stdout.println("{\"message\":\"Error authenticating club\"}");
            context.log("ERROR: AddEventServlet: " + e.getMessage());
            return;
        }

        clubName = username;

        if (!parseParams(request, response, stdout)) return;

        try (Connection database = DB.connectPublic()) {
            String query = "INSERT INTO events (club_name, event_name, event_description, event_start, event_end, event_place, tags) VALUES (?, ?, ?, ?, ?, ?, ?);";
            PreparedStatement statement = database.prepareStatement(query);
            statement.setString(1, clubName);
            statement.setString(2, eventName);
            statement.setString(3, eventDescription);
            statement.setTimestamp(4, eventStart);
            statement.setTimestamp(5, eventEnd);
            statement.setString(6, eventPlace);
            statement.setArray(7, database.createArrayOf("text", tags != null ? tags.toList().toArray() : new String[]{}));

            int result = statement.executeUpdate();
            if (result == 0) {
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                stdout.println("{\"message\":\"Error adding event\"}");
            } else {
                response.setStatus(HttpServletResponse.SC_OK);
                stdout.println("{\"message\":\"Event added successfully\"}");
            }
        } catch (SQLException | NamingException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            stdout.println("{\"message\":\"Database error: " + e.getMessage() + "\"}" );
            context.log("ERROR: AddEventServlet: " + e.getMessage());
        }
    }
}