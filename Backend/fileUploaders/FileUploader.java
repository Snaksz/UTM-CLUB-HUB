package fileUploaders;

import org.apache.tika.Tika;
import org.apache.tika.exception.TikaException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * This class is abstract for a reason. It implements the basic functionality of
 * uploading a file to the server, but it makes no effort in verifying the integrity
 * of the files. For example, if used directly, you are inviting Mr. Bergen to upload a
 * script instead of an image. So, to use this, make a subclass, do your integrity checks,
 * then call the corresponding function from here.
 */
abstract public class FileUploader {
    public static final String UPLOADS_PATH = "/opt/tomcat/secure/uploads";

    /** Use this for integrity checks. See {@link org.apache.tika.detect.Detector} */
    protected Tika tika;

    /**
     * Uploads the file to the uploads directory
     * @param fileContent InputStream with the file contents
     * @param relativePath relative path to the destination
     * @return true iff successful
     * @throws IOException on read errors
     */
    public boolean uploadFile(InputStream fileContent, String relativePath) throws IOException {
        if (!fileContent.markSupported()) throw new IOException("Mark not supported. That should not happen");

        Path uploadDir = Paths.get(UPLOADS_PATH);
        Files.copy(fileContent, uploadDir.resolve(relativePath), StandardCopyOption.REPLACE_EXISTING);

        return true;
    }

    /**
     * Retrieves the file from the uploads directory
     * @param relativePath relative path to the source
     * @return InputStream of the source
     * @throws IOException on read errors
     */
    public InputStream retrieveFile(String relativePath) throws IOException {
        Path uploadDir = Paths.get(UPLOADS_PATH);
        return Files.newInputStream(uploadDir.resolve(relativePath));
    }
}
