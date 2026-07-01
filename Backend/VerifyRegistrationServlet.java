import jakarta.mail.MessagingException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.json.JSONObject;

import javax.naming.NamingException;
import java.io.BufferedReader;
import java.io.IOException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.regex.Pattern;

@WebServlet("/VerifyRegistrationServlet")
public class VerifyRegistrationServlet extends HttpServlet {

    private String generateVerificationCode() {
        SecureRandom random = new SecureRandom();
        StringBuilder codeBuilder = new StringBuilder();
        // Generate 6 digits for code
        for (int i = 0; i < 6; i++) {
            codeBuilder.append(random.nextInt(10));
        }
        return codeBuilder.toString();
    }

    private void insertData(String email, String code, String username, String secondaryName, String password)
            throws SQLException, NamingException {
        Connection database = DB.connectPrivate();

        String query =  "INSERT INTO verification_codes (email, code, username, secondary_name, pwd_hash, pwd_salt, attempts)" +
                "VALUES (?, ?, ?, ?, ?, ?, 0) ON CONFLICT (email) DO UPDATE SET code = EXCLUDED.code, " +
                "username = EXCLUDED.username, secondary_name = EXCLUDED.secondary_name, pwd_hash = EXCLUDED.pwd_hash, " +
                "pwd_salt = EXCLUDED.pwd_salt, attempts = 0";
        PreparedStatement stmt = database.prepareStatement(query);
        stmt.setString(1, email);
        stmt.setString(2, code);
        stmt.setString(3, username);
        stmt.setString(4, secondaryName);

        String[] hashAndSalt = Authenticator.generateHashAndSalt(password);

        stmt.setString(5, hashAndSalt[0]);
        stmt.setString(6, hashAndSalt[1]);

        if (stmt.executeUpdate() == 0) throw new SQLException("Error updating the codes table");
    }

    private void sendEmailWithCode(String email, String username, String code) throws MessagingException {
        String body = "Hi " +
                username +
                "!\n\n" +
                "Enter this code to finish registering on our platform:\n\n" +
                "\t" +
                code +
                "\n\n" +
                "Cheers,\n" +
                "UTMClubHub Developers Team";
        EmailSender.sendEmail(email, "UTMClubHub: Verification Code for Registration", body);
    }

    private boolean inputValidation(HttpServletResponse response, String email, String username,
                                    String secondaryName, String password)
            throws IOException, SQLException, NamingException {
        if (email == null || username == null || password == null || secondaryName == null) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType("application/json");
            response.getOutputStream().println("{\"message\":\"Missing inputs.\"}");
            return false;
        }

        if (!Pattern.matches("\\w{1,31}", username)) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType("application/json");
            response.getOutputStream().println("{\"message\":\"Invalid input. Username must only contain letters (a-z, A-Z), digits (0-9), or underscores (_)\"}");
            return false;
        }

        if (!Pattern.matches(".{1,100}", email)) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType("application/json");
            response.getOutputStream().println("{\"message\":\"Sorry, your email appears to be too long for us to process...\"}");
            return false;
        }

        if (!Pattern.matches("[\\w\\V.,:;?!()|]{1,100}", secondaryName)) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType("application/json");
            response.getOutputStream().println("{\"message\":\"Invalid input. Username must only contain letters (a-z, A-Z), digits (0-9), spaces, or some symbols (.,:;?!()|)\"}");
            return false;
        }

        Connection database = DB.connectPrivate();
        String query = "SELECT * from users WHERE username = ?";

        PreparedStatement stmt = database.prepareStatement(query);
        stmt.setString(1, username);
        ResultSet rs = stmt.executeQuery();

        if (rs.next()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType("application/json");
            response.getOutputStream().println("{\"message\":\"An account with this username already exists\"}");
            return false;
        }

        query = "SELECT * from users WHERE email = ?";

        stmt = database.prepareStatement(query);
        stmt.setString(1, email);
        rs = stmt.executeQuery();

        if (rs.next()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType("application/json");
            response.getOutputStream().println("{\"message\":\"An account with this email already exists\"}");
            return false;
        }

        return true;
    }

    /**
     * Intended for initiating registration verification. Sends verification code to the user
     * and saves the user data in a table.
     * @param request Must contain parameters email, username, password, and secondary_name. Otherwise, status is set to {@code SC_BAD_REQUEST}
     */
    @Override
    public void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        String email = request.getParameter("email");
        String username = request.getParameter("username");
        String password = request.getParameter("password");
        String secondaryName = request.getParameter("secondary_name");

        try {
            if (!inputValidation(response, email, username, secondaryName, password)) return;
        } catch (SQLException | NamingException e) {
            getServletContext().log(e.getMessage());
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.setContentType("application/json");
            response.getOutputStream().println("{\"message\":\"We are experiencing some issues at the moment. Please try again later.\"}");
            return;
        }

        String code = generateVerificationCode();

        try {
            insertData(email, code, username, secondaryName, password);
        } catch (SQLException | NamingException e) {
            getServletContext().log(e.getMessage());
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.setContentType("application/json");
            response.getOutputStream().println("{\"message\":\"We are experiencing some issues at the moment. Please try again later.\"}");
            return;
        }

        try {
            sendEmailWithCode(email, username, code);
        } catch (MessagingException e) {
            getServletContext().log(e.getMessage());
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType("application/json");
            response.getOutputStream().println("{\"message\":\"Could not send the email. Please try again later.\"}");
            return;
        }

        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json");
        response.getOutputStream().println("{\"message\":\"All good in the hood.\"}");
    }

    /**
     * Increments the number of attempts used, and deletes the code entry if attempts are over 3.
     * Returns true iff deleted.
     */
    private boolean incrementAttemptsOrDeleteIfTooMany(String email, Connection database) throws SQLException {
        String query1 = "UPDATE verification_codes SET attempts = attempts + 1 WHERE email = ?";
        PreparedStatement stmt1 = database.prepareStatement(query1);
        stmt1.setString(1, email);
        stmt1.executeUpdate();

        String query2 = "DELETE FROM verification_codes WHERE email = ? AND attempts >= 3";
        PreparedStatement stmt2 = database.prepareStatement(query2);
        stmt2.setString(1, email);
        return stmt2.executeUpdate() != 0;
    }

    private void deleteCodeEntry(String email, Connection database) throws SQLException {
        String query2 = "DELETE FROM verification_codes WHERE email = ?";
        PreparedStatement stmt2 = database.prepareStatement(query2);
        stmt2.setString(1, email);

        stmt2.executeUpdate();
    }

    private void insertIntoUserTables(Connection database,
                                      String email, String username, String secondaryName,
                                      String pwd_hash, String pwd_salt)
            throws SQLException {

        String query =  "INSERT INTO users (username, email, pwd_hash, pwd_salt) VALUES (?, ?, ?, ?) " +
                "ON CONFLICT DO NOTHING";
        PreparedStatement stmt = database.prepareStatement(query);
        stmt.setString(1, username);
        stmt.setString(2, email);
        stmt.setString(3, pwd_hash);
        stmt.setString(4, pwd_salt);

        stmt.executeUpdate();

        query =  "INSERT INTO profiles (user_id, username, secondary_name, profile_picture_url) VALUES " +
                "((SELECT user_id FROM users WHERE username = ?), ?, ?, '')";
        stmt = database.prepareStatement(query);
        stmt.setString(1, username);
        stmt.setString(2, username);
        stmt.setString(3, secondaryName);

        stmt.executeUpdate();
    }

    /**
     * Intended for accepting user's response to verification code prompt. If successful, creates all
     * appropriate entries in the tables.
     * @param request must contain a JSON string with keys email and code
     */
    @Override
    public void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        String email, code;
        try (BufferedReader reader = request.getReader()) {
            StringBuilder jsonBuilder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                jsonBuilder.append(line);
            }

            JSONObject inputJson = new JSONObject(jsonBuilder.toString());

            email = inputJson.getString("email");
            code = inputJson.getString("code");
        } catch (IOException e) {
            getServletContext().log(e.getMessage());
            return;
        }

        try (Connection database = DB.connectPrivate()) {
            String query = "SELECT * from verification_codes WHERE email = ?";

            PreparedStatement stmt = database.prepareStatement(query);
            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();

            if (!rs.next()) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.setContentType("application/json");
                response.getOutputStream().println("{\"message\":\"Oops, seems like you shouldn't be here...\"}");
                return;
            }

            if (!rs.getString("code").equals(code)) {
                if (incrementAttemptsOrDeleteIfTooMany(email, database)) {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    response.setContentType("application/json");
                    response.getOutputStream().println("{\"message\":\"Too many incorrect attempts\"}");
                    return;
                } else {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    response.setContentType("application/json");
                    response.getOutputStream().println("{\"message\":\"Incorrect Code. Please try again.\"}");
                    return;
                }
            }

            email = rs.getString("email");
            String username = rs.getString("username");
            String secondaryName = rs.getString("secondary_name");
            String pwd_hash = rs.getString("pwd_hash");
            String pwd_salt = rs.getString("pwd_salt");

            database.setAutoCommit(false);

            deleteCodeEntry(email, database);
            insertIntoUserTables(database, email, username, secondaryName, pwd_hash, pwd_salt);

            database.commit();

            response.setStatus(HttpServletResponse.SC_OK);
            response.setContentType("application/json");
            response.getOutputStream().println("{\"message\":\"Correct Code\"}");
        } catch (SQLException | NamingException e) {
            getServletContext().log(e.getMessage());
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.setContentType("application/json");
            response.getOutputStream().println("{\"message\":\"We are experiencing some issues at the moment. Please try again later.\"}");
        }
    }
}
