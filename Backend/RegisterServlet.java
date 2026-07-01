import jakarta.mail.MessagingException;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import javax.naming.NamingException;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;

@WebServlet("/RegisterServlet")
public class RegisterServlet extends HttpServlet {

    @Override
    public void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        response.setContentType("text/html");
        response.sendRedirect("/UTMClubHub/register");
    }

    @Override
    public void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        String username = request.getParameter("username");
        String password = request.getParameter("password");
        String email = request.getParameter("email");
        String secondaryName = request.getParameter("secondaryName");

        Connection loginDB;
        try {
            loginDB = DB.connectPrivate();
        } catch (NamingException | SQLException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            ServletContext context = getServletContext();
            context.log(e.getMessage());
            return;
        }

        try {
            User.createUser(loginDB, username, email, password);
        } catch (User.UserExistsException e) {
            PrintWriter writer = response.getWriter();
            writer.println("User with this username already exists");
            ServletContext context = getServletContext();
            context.log(e.getMessage());
            return;
        } catch (SQLException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            ServletContext context = getServletContext();
            context.log(e.getMessage());
            return;
        }

        int userId;

        try {
            userId = User.loadPrivateUserData(loginDB, username, password, true).userId;
        } catch (SQLException | NamingException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            ServletContext context = getServletContext();
            context.log(e.getMessage());
            return;
        }

        try {
            Profile.createProfile(userId, username, secondaryName, "", loginDB);
        } catch (SQLException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            ServletContext context = getServletContext();
            context.log(e.getMessage());
            return;
        } catch (Profile.ProfileExistsException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            ServletContext context = getServletContext();
            context.log("RegisterServlet: Profile.ProfileExistsException");
            return;
        }

        PrintWriter writer = response.getWriter();
        writer.println("User registered");

        try {
            EmailSender.sendEmail(email, "Subject", "Body");
        } catch (MessagingException e) {
            throw new RuntimeException(e);
        }
    }
}
