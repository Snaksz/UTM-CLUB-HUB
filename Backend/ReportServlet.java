import jakarta.mail.MessagingException;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import javax.naming.NamingException;

import org.json.JSONObject;

import jakarta.servlet.http.HttpSession;

import java.io.BufferedReader;
import java.io.IOException;
import java.sql.*;

@WebServlet("/ReportServlet")
public class ReportServlet extends HttpServlet {

    @Override
    public void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        response.setContentType("text/html");
        response.sendRedirect("/UTMClubHub/login");
    }

    private String fetchEmail(String username, Connection database) throws IOException, SQLException {
        String query = "SELECT email FROM users WHERE username = ?";
        PreparedStatement stmt = database.prepareStatement(query);
        stmt.setString(1, username);
        ResultSet res = stmt.executeQuery();
        res.next();
        return res.getString("email");
    }

    private void addReportToDB(int post_id, Connection database) throws IOException, SQLException {
        String query = "INSERT INTO reports (post_id) VALUES (?)";
        PreparedStatement stmt = database.prepareStatement(query);
        stmt.setInt(1, post_id);
        stmt.executeUpdate();
    }

    private int fetchReportID(int post_id, Connection database) throws IOException, SQLException {
        String query = "SELECT report_id FROM reports WHERE post_id = ?";
        PreparedStatement stmt = database.prepareStatement(query);
        stmt.setInt(1, post_id);
        ResultSet res = stmt.executeQuery();
        res.next();
        return res.getInt("report_id");
    }

    @Override
    public void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        int postId;
        try (BufferedReader reader = request.getReader()) {
            StringBuilder jsonBuilder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                jsonBuilder.append(line);
            }

            JSONObject inputJson = new JSONObject(jsonBuilder.toString());

            postId = inputJson.getInt("post_id");
        } catch (IOException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            ServletContext context = getServletContext();
            context.log("Error parsing json: " + e.getMessage());
            return;
        }

        HttpSession session = request.getSession(false);
        if (session == null) {
            response.sendRedirect("/UTMClubHub/login");
            return;
        }
        String username = (String)session.getAttribute("username");

        Connection loginDB, clubhub;
        try {
            loginDB = DB.connectPrivate();
            clubhub = DB.connectPublic();
        } catch (NamingException | SQLException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            ServletContext context = getServletContext();
            context.log("Error connecting to db: " + e.getMessage());
            return;
        }

        String email;
        int reportId;

        try {
            email = fetchEmail(username, loginDB);
        } catch (SQLException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            ServletContext context = getServletContext();
            context.log("Error fetching email: " + e.getMessage());
            return;
        }

        try {
            addReportToDB(postId, clubhub);
            reportId = fetchReportID(postId, clubhub);
        } catch (SQLException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            ServletContext context = getServletContext();
            context.log("Error inserting into reports table: " + e.getMessage());
            return;
        }

        try {
            EmailSender.sendEmail(email, "Your Report Was Received", "Report ID: " + reportId + "\nPost ID: " + postId + "\n\nCheers,\nUTMClubHub Team");
        } catch (MessagingException e) {
            getServletContext().log(e.getMessage());
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
    }
}
