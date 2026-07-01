import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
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

@WebServlet("/EventSearchServlet")
public class EventSearchServlet extends HttpServlet {
    /**
     * Not meant to be called
     */
    @Override
    public void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
    }

    // Search parameters
    private String clubName;
    private String eventName;
    private Timestamp earliestDate, latestDate;
    private JSONArray tags;
    private int maxLoad;

    private boolean setUpParams(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("username") == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getOutputStream().println("{\"message\":\"User must be logged in.\"}");
            return false;
        }

        String jsonString = request.getParameter("params");
        if (jsonString == null) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType("application/json");
            response.getOutputStream().println("{\"message\":\"No search parameters.\"}");
            return false;
        }

        JSONObject json = new JSONObject(jsonString);

        try {
            maxLoad = json.getInt("max_load");
        } catch (JSONException e) {
            maxLoad = 10;
        }

        try {
            clubName = json.getString("club_name");
        } catch (JSONException e) {
            clubName = null;
        }

        try {
            eventName = json.getString("event_name");
        } catch (JSONException e) {
            eventName = null;
        }

        try {
            String earliestDateString = json.getString("earliest_date");
            DateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            format.setLenient(false);
            earliestDate = new Timestamp(format.parse(earliestDateString).getTime());
        } catch (JSONException | ParseException e) {
            earliestDate = null;
        }

        try {
            String latestDateString = json.getString("latest_date");
            DateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            format.setLenient(false);
            latestDate = new Timestamp(format.parse(latestDateString).getTime());
        } catch (JSONException | ParseException e) {
            latestDate = null;
        }

        try {
            tags = json.getJSONArray("tags");
        } catch (JSONException e) {
            tags = null;
        }

        return true;
    }

    private String escapeSpecialChar(String str) {
        return str.replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }

    private PreparedStatement setUpQuery(Connection database, String query) throws SQLException {
        PreparedStatement statement = database.prepareStatement(query);
        int count = 1;
        if (clubName != null) statement.setString(count++, "%" + escapeSpecialChar(clubName) + "%");
        if (eventName != null) statement.setString(count++, "%" + escapeSpecialChar(eventName) + "%");
        if (earliestDate != null) statement.setTimestamp(count++, earliestDate);
        if (latestDate != null) statement.setTimestamp(count++, latestDate);
        if (tags != null) statement.setArray(count++, database.createArrayOf("text", tags.toList().toArray()));
        if (maxLoad > 0) statement.setInt(count, maxLoad);

        return statement;
    }

    private JSONObject jsonifyEventData(ResultSet rs) throws SQLException{
        JSONObject event = new JSONObject();
        event.put("club_name", rs.getString("club_name"));
        event.put("event_name", rs.getString("event_name"));
        event.put("event_description", rs.getString("event_description"));
        event.put("event_start", rs.getString("event_start"));
        event.put("event_end", rs.getString("event_end"));
        event.put("event_place", rs.getString("event_place"));
        String[] arr = (String[])rs.getArray("tags").getArray();
        event.put("tags", (new JSONArray(arr)).toString());

        return event;
    }

    /**
     * Search and return events. Takes POST request parameter
     * {@code params} which stores the following search parameters in JSON format:<br/>
     * {@code int max_load}. Maximum number of events to return. Set to 0 to load all (not recommended). If unspecified
     * default value of 10 is taken.<br/>
     * {@code str club_name} (Optional). Filter by club name which is to be the exact club name.<br/>
     * {@code str event_name} (Optional). Filter by event name to keep events that start with the value of this parameter.<br/>
     * {@code date earliest_date} (Optional). Filter by event date to keep events occurring on or after the value of this parameter.<br/>
     * {@code date latest_date} (Optional). Filter by event date to keep events occurring on or before the value of this parameter.<br/>
     * {@code str[] tags} (Optional). Filter by tags to keep events that have all the given tags
     * <br/><br/>
     * Returns JSON string with a field {@code data} which points to an array containing JSON strings with fields<br/>
     * {@code club_name} Name of the club hosting the event<br/>
     * {@code event_name} Name of the event<br/>
     * {@code event_description} Description of the event<br/>
     * {@code event_start} Time of the start of the event<br/>
     * {@code event_end} Time of the end of the event<br/>
     * {@code event_place} Time of the end of the event<br/>
     * {@code tags} Tags for this event<br/><br/>
     * Note that if you want to make request to this with no search parameters, you must still add an empty
     * JSON string as a request parameter {@code params}
     */
    @Override
    public void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        if (!setUpParams(request, response)) return;

        String query = "SELECT * FROM events WHERE 1=1 " +
                ((clubName != null) ? "AND club_name LIKE ? ESCAPE '!' ": "") +
                ((eventName != null) ? "AND event_name LIKE ? ESCAPE '!' ": "") +
                ((earliestDate != null) ? "AND event_start > ? ": "") +
                ((latestDate != null) ? "AND event_start <= ? ": "") +
                ((tags != null) ? "AND tags <@ ? ": "") +
                "ORDER BY event_start DESC " +
                ((maxLoad > 0) ? "LIMIT ?": "");

        try (Connection database = DB.connectPublic()) {
            ResultSet rs = setUpQuery(database, query).executeQuery();

            JSONArray jsonArray = new JSONArray();

            while (rs.next()) jsonArray.put(jsonifyEventData(rs).toString());

            response.setStatus(HttpServletResponse.SC_OK);
            response.setContentType("application/json");
            JSONObject data = new JSONObject();
            data.put("message", "ok");
            data.put("data", jsonArray.toString());
            response.getOutputStream().println(data.toString());
        }
        catch (SQLException | NamingException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.setContentType("application/json");
            response.getOutputStream().println("{\"message\":\"Error fetching events\"}");

            getServletContext().log("ERROR: SQL event fetch: " + e.getMessage());
        }
    }
}
