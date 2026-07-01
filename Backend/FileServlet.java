import fileUploaders.FileUploader;
import fileUploaders.ImageUploader;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import org.apache.tika.Tika;
import org.apache.tika.io.TikaInputStream;
import org.apache.tika.metadata.Metadata;

import javax.naming.NamingException;
import java.io.*;
import java.sql.Connection;
import java.sql.SQLException;

@WebServlet("/FileServlet")
@MultipartConfig(
        fileSizeThreshold = 1024 * 1024 * 2, // 2MB
        maxFileSize = 1024 * 1024 * 10,      // 10MB
        maxRequestSize = 1024 * 1024 * 50    // 50MB
)
public class FileServlet extends HttpServlet {
    public final String TYPE_PROFILE_PICTURE = "PROFILE_PICTURE";
    public final String TYPE_CALENDAR = "CALENDAR";
    private void getProfilePicture(HttpServletRequest request, HttpServletResponse response, String username)
            throws IOException, ServletException {
        String fileName;
        try (Connection db = DB.connectPublic()) {
            Profile.ProfileData profileData = Profile.getProfile(username, db);
            if (profileData.profilePictureURL.isEmpty()) throw new IOException();
            fileName = profileData.profilePictureURL;
        } catch (SQLException | NamingException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            ServletContext context = getServletContext();
            context.log("Error on getting profile pic: " + e.getMessage());
            return;
        } catch (Profile.ProfileDoesNotExistException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return;
        } catch (IOException e) {
            fileName = "profiles/default-profile.webp";
        }

        response.setStatus(HttpServletResponse.SC_OK);

        ImageUploader imageUploader = new ImageUploader();
        InputStream profilePictureStream = imageUploader.retrieveFile(fileName);

        Tika tika = new Tika();
        String fileData = tika.detect(TikaInputStream.get(profilePictureStream), new Metadata());
        response.setContentType(fileData);

        profilePictureStream = imageUploader.retrieveFile(fileName);

        response.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");

        long totalBytes = 0;
        try (OutputStream outputStream = response.getOutputStream()) {
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = profilePictureStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
                totalBytes += bytesRead;
            }
        } finally {
            profilePictureStream.close(); // Ensure the InputStream is closed
        }
        response.setContentLengthLong(totalBytes);

    }
    @Override
    public void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        String typeStr = request.getParameter("type");
        HttpSession session = request.getSession(false);
        if (session == null) {
            response.sendRedirect("/UTMClubHub/login");
            return;
        }
        String username = (String)session.getAttribute("username");
        if (username == null || typeStr == null) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        switch (typeStr) {
            case TYPE_PROFILE_PICTURE -> getProfilePicture(request, response, username);
        }
    }

    private void uploadProfilePicture(HttpServletRequest request,
                                      HttpServletResponse response,
                                      String username,
                                      InputStream inputStream,
                                      ImageUploader uploader)
            throws IOException, ServletException {

        uploader.uploadFile(inputStream, "profiles/" + username + "-profile");

        try (Connection db = DB.connectPrivate()){
            Profile.ProfileData profile = Profile.getProfile(username, db);
            String filename = findFilename(FileUploader.UPLOADS_PATH + "/profiles", username + "-profile");
            if (filename.isBlank()) return;
            profile.profilePictureURL = "profiles/" + filename;
            Profile.updateProfile(profile, db);
        } catch (SQLException | NamingException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            ServletContext context = getServletContext();
            context.log("Error on getting profile pic: " + e.getMessage());
        } catch (Profile.ProfileDoesNotExistException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        }
    }

    @Override
    public void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        response.setContentType("text/html");
        PrintWriter out = response.getWriter();

        HttpSession session = request.getSession(false);
        if (session == null) {
            response.sendRedirect("/UTMClubHub/login");
            return;
        }
        String username = (String)session.getAttribute("username");

        try {
            // Get the file part from the request
            Part filePart = request.getPart("image");
            if (filePart == null || filePart.getSize() == 0) {
                out.println("{\"message\":\"No file uploaded or file is empty.\"}");
                response.setStatus(HttpServletResponse.SC_NO_CONTENT);
                return;
            }

            // Get the InputStream of the uploaded file
            InputStream inputStream = filePart.getInputStream();

            ImageUploader uploader = new ImageUploader();
            uploadProfilePicture(request, response, username, inputStream, uploader);

            // Always close the InputStream after use
            inputStream.close();
        } catch (IOException e) {
            out.println("{\"message\":\"An error occurred while processing the uploaded file: " + e.getMessage() + "\"}");
            ServletContext context = getServletContext();
            context.log("Error while processing the uploaded file: " + e.getMessage());
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            return;
        }

        out.println("{\"message\":\"File received.\"}");
    }

    private String findFilename(String dirPath, String start) {
        File dir = new File(dirPath);
        File[] files = dir.listFiles(file -> file.getName().startsWith(start));
        if (files == null || files.length == 0) return "";
        return files[0].getName();
    }
}
