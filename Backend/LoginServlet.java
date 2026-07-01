import java.io.*;
import java.sql.*;
import java.util.Arrays;

import jakarta.servlet.*;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.json.JSONObject;

import javax.naming.NamingException;

@WebServlet("/LoginServlet")
public class LoginServlet extends HttpServlet {

    @Override
    public void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
    	response.setContentType("text/html");
        response.sendRedirect("/UTMClubHub/login");
    }

    private String fetch_profile(String username, Connection loginDB) throws SQLException, NamingException {
        String userIdQuery = "SELECT user_id FROM users WHERE username = ?";
        int userId;
        PreparedStatement stmt = loginDB.prepareStatement(userIdQuery);
        stmt.setString(1, username);
        ResultSet rs = stmt.executeQuery();

        if (!rs.next()) return "No such user exists";

        userId = rs.getInt(1);

        Profile.ProfileData profileData = Profile.getProfile(userId, loginDB);

        if (profileData == null) return "No profile data available";

        return profileData.toJSONString();
    }

    @Override
    public void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        String username = request.getParameter("username");
        String password = request.getParameter("password");
	    ServletContext context = getServletContext();

        Connection loginDB;

        try {
            loginDB = DB.connectPrivate();
        } catch (NamingException | SQLException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            context.log("LoginServlet: Error on connection to DB\n" + e.getMessage());
            return;
        }

        try {
            switch (Authenticator.authenticate(loginDB, username, password)) {
                case Authenticator.INVALID_USERNAME -> {
                    PrintWriter writer = response.getWriter();
                    writer.println("User not found");
                    return;
                }
                case Authenticator.INVALID_PASSWORD -> {
                    PrintWriter writer = response.getWriter();
                    writer.println("Incorrect password");
                    return;
                }
            }
        } catch (SQLException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            context.log("LoginServlet: Error on authentication\n" + e.getMessage());
        }

        HttpSession session;
        if (request.getSession(false) != null) request.changeSessionId();
        session = request.getSession(true);

        session.setAttribute("username", username);

        response.sendRedirect("/UTMClubHub/profile");
   }
}
