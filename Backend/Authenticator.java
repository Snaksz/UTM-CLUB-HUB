import javax.naming.NamingException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

/**
 * The {@code Authenticator} class handles user authentication by securely hashing passwords and
 * verifying them against records in a database. The class ensures that passwords are not exposed in plain text.
 */
public class Authenticator {
    /** Return values for authenticate */
    public final static int LOGIN_SUCCESS = 0;
    public final static int INVALID_USERNAME = 1;
    public final static int INVALID_PASSWORD = 2;

    /**
     * Generates a random 16-byte salt to be used in password hashing.
     *
     * @return 16-byte array.
     */
    private static byte[] generateSalt() {
        SecureRandom rand = new SecureRandom();
        byte[] salt = new byte[16];
        rand.nextBytes(salt);
        return salt;
    }

    /**
     * Authenticates a user by checking if the provided username and password match the records in the database.
     *
     * @param username The username of the user.
     * @param password The password of the user.
     * @return  {@code LOGIN_SUCCESS} if the user is successfully authenticated;
     *          {@code INVALID_USERNAME} or {@code INVALID_PASSWORD} otherwise.
     */
    public static int authenticate(Connection database, String username, String password) throws SQLException {
        // Example implementation, modify this as needed
        String query = "SELECT pwd_hash, pwd_salt FROM users WHERE username=?";
        PreparedStatement stmt = database.prepareStatement(query);
        stmt.setString(1, username);
        ResultSet rs = stmt.executeQuery();

        if (rs.next()) {
            String storedHash = rs.getString("pwd_hash");
            String salt = rs.getString("pwd_salt");

            // Hash the input password with the retrieved salt and compare to stored hash
            String hashedPassword = hashPassword(password, HexFormat.of().parseHex(salt));
            return storedHash.equals(hashedPassword) ? LOGIN_SUCCESS : INVALID_PASSWORD;
        }
        return INVALID_USERNAME;
    }

    /**
     * Produces a random salt and hashes the password with it
     * @param password Password to hash
     * @return Array containing hashed password and its salt in hex format (in this order)
     */
    public static String[] generateHashAndSalt(String password) {
        byte[] salt = generateSalt();
        return new String[] {hashPassword(password, salt), HexFormat.of().formatHex(salt)};
    }

    /**
     * Adds a salt and hashed password to the user's entry in the database.
     * This function does not create the user's entry, it only updates an existing one.
     * @param username username of the user to update
     * @param password new password
     * @return true on success
     */
    public static boolean addUserPassword(Connection database, String username, String password) {
        String query = "UPDATE users SET pwd_hash = ?, pwd_salt = ? WHERE username = ?";
        try (PreparedStatement stmt = database.prepareStatement(query)) {

            String[] hashAndSalt = generateHashAndSalt(password);

            stmt.setString(1, hashAndSalt[0]);
            stmt.setString(2, hashAndSalt[1]);
            stmt.setString(3, username);

            if (stmt.executeUpdate() > 0) return true;
            else System.out.println("User entry does not exist");

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Placeholder for a password hashing function. This should hash the password with a given salt.
     *
     * @param password The password to hash.
     * @param salt The salt to apply to the password.
     * @return The hashed password as a hexadecimal string.
     */
    private static String hashPassword(String password, byte[] salt) {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }

        byte[] passwordBytes = password.getBytes(StandardCharsets.UTF_8);

        byte[] saltedPasswordBytes = new byte[passwordBytes.length + salt.length];
        System.arraycopy(passwordBytes, 0, saltedPasswordBytes, 0, passwordBytes.length);
        System.arraycopy(salt, 0, saltedPasswordBytes, passwordBytes.length, salt.length);

        return HexFormat.of().formatHex(digest.digest(saltedPasswordBytes));
    }

    public static boolean isClub(String username) throws SQLException, NamingException {
        String query = "SELECT * FROM clubs WHERE username=?";
        Connection database = DB.connectPublic();
        PreparedStatement stmt = database.prepareStatement(query);
        stmt.setString(1, username);
        ResultSet rs = stmt.executeQuery();
        return rs.next();
    }
}
