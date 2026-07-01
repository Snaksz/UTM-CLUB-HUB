import fileUploaders.ImageUploader;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.json.JSONObject;

import javax.naming.NamingException;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.stream.Collectors;

/**
 * Make a GET request to retrieve profile data. This can be done by any user.
 * Make a POST request to update a profile. This requires some form of authentication from the user.
 */
@WebServlet("/ProfilesServlet")
public class ProfilesServlet extends HttpServlet {
    @Override
    public void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        HttpSession session = request.getSession(false);
        if (session == null) {
            response.sendRedirect("/UTMClubHub/login");
            return;
        }
        String username = (String)session.getAttribute("username");

        ServletContext context = getServletContext();

        if (username == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        try (Connection clubhubDB = DB.connectPublic()) {
            response.setContentType("application/json");

            PrintWriter writer = response.getWriter();
            Profile.ProfileData profileData = Profile.getProfile(username, clubhubDB);
            writer.println(profileData.toJSONString());
            response.setStatus(HttpServletResponse.SC_OK);
        } catch (SQLException | NamingException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            context.log("ProfilesServlet: " + e.getMessage());
        } catch (Profile.ProfileDoesNotExistException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        }
    }
    @Override
    public void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        HttpSession session = request.getSession(false);
        if (session == null) {
            response.sendRedirect("/UTMClubHub/login");
            return;
        }
        String username = (String)session.getAttribute("username");

        ServletContext context = getServletContext();
        try (Connection loginDB = DB.connectPrivate()) {
            Profile.ProfileData profileData = Profile.getProfile(username, loginDB);

            StringBuilder jsonBuilder = new StringBuilder();
            String line;
            while ((line = request.getReader().readLine()) != null) {
                jsonBuilder.append(line);
            }

            JSONObject jsonObject = new JSONObject(jsonBuilder.toString());
            
            String secondaryName;
            if ((secondaryName = jsonObject.getString("secondaryName")) != null)
                profileData.secondaryName = secondaryName;

            Profile.updateProfile(profileData, loginDB);
            response.setStatus(HttpServletResponse.SC_OK);
        } catch (SQLException | NamingException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            context.log("ProfilesServlet: " + e.getMessage());
        } catch (Profile.ProfileDoesNotExistException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        }
    }
}
