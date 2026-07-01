package fileUploaders;

import org.apache.tika.Tika;
import org.apache.tika.io.TikaInputStream;
import org.apache.tika.metadata.Metadata;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

/**
 * This class is used to upload images to the server.
 * <p>
 * <b>IMPORTANT NOTE:</b>
 * <p>
 * For security reasons, the paths that the methods of this class will take in must be
 * generated on the server! It is extremely easy to intercept a
 * POST request and make the parameters whatever you want, even if you
 * sanitize the input on frontend. That can end extremely badly.
 */
public class ImageUploader extends FileUploader {

    private static final Map<String, String> MIME_TYPE_TO_EXTENSION = new HashMap<>() {{
            put("image/jpeg", "jpg");
            put("image/png", "png");
            put("image/webp", "webp");
    }};

    public ImageUploader() {
        tika = new Tika();
    }

    /**
     * Verifies the integrity of the file and fixes the file extension in the path.
     * That is, it checks if {@code fileContent} is indeed an image, then returns the relative path
     * with the correct file extension. Returns {@code null} on failure.
     * @param fileContent InputStream with the file contents
     * @return fixed path or {@code null} if integrity check fails or image is of unsupported type
     * @throws IOException on read errors
     */
    private String verifyFileIntegrityAndFixPath(InputStream fileContent, String relativePath) throws IOException {
        String fileData = tika.detect(TikaInputStream.get(fileContent), new Metadata());

        if (!MIME_TYPE_TO_EXTENSION.containsKey(fileData)) return null;

        if (relativePath.endsWith(MIME_TYPE_TO_EXTENSION.get(fileData)))
            return relativePath;

        return relativePath + "." + MIME_TYPE_TO_EXTENSION.get(fileData);
    }

    /**
     * Uploads the file to the uploads directory
     * @param fileContent InputStream with the file contents
     * @param relativePath relative path to the destination
     * @return true iff successful
     * @throws IOException on read errors
     */
    @Override
    public boolean uploadFile(InputStream fileContent, String relativePath) throws IOException {
        relativePath = verifyFileIntegrityAndFixPath(fileContent, relativePath);
        if (relativePath == null) return false;
        return super.uploadFile(fileContent, relativePath);
    }
}
