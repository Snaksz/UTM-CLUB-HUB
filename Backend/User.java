import jakarta.servlet.ServletContext;

import javax.naming.NamingException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * This class should only be used to either create a user,
 * or to update user's private information.
 * For this reason, every method (other than {@code createUser}) re-authenticates the user.
 */
public class User {
    public static class PrivateUserData {
        public int userId;
        public String username, email;
        public LocalDateTime createdAt;
        public Profile.ProfileData profileData;
        public PrivateUserData(
                int userId,
                String username,
                String email,
                LocalDateTime createdAt,
                Profile.ProfileData profileData)
        {
            this.userId = userId;
            this.username = username;
            this.email = email;
            this.createdAt = createdAt;
            this.profileData = profileData;
        }
    }

    public static class InvalidUsernameException extends RuntimeException {}
    public static class InvalidPasswordException extends RuntimeException {}
    public static class UserExistsException extends RuntimeException {}

    public static void createUser(
            Connection database,
            String username,
            String email,
            String password)
            throws UserExistsException, SQLException
    {
        String query =  "INSERT INTO users (username, email, pwd_hash, pwd_salt) VALUES (?, ?, ?, ?) " +
                        "ON CONFLICT DO NOTHING";
        PreparedStatement stmt = database.prepareStatement(query);
        String[] hashAndSalt = Authenticator.generateHashAndSalt(password);
        stmt.setString(1, username);
        stmt.setString(2, email);
        stmt.setString(3, hashAndSalt[0]);
        stmt.setString(4, hashAndSalt[1]);

        if (stmt.executeUpdate() == 0) throw new UserExistsException();
    }

    public static boolean updateUserPassword(Connection database, String username, String password) throws SQLException {
        attemptAuthenticate(database, username, password); // Throws appropriate errors on failure
        return Authenticator.addUserPassword(database, username, password);
    }

    public static PrivateUserData loadPrivateUserData(Connection database, String username, String password)
            throws InvalidUsernameException, InvalidPasswordException, SQLException, NamingException {
        return loadPrivateUserData(database, username, password, false);
    }

    public static PrivateUserData loadPrivateUserData(Connection database, String username, String password, boolean noProfile)
            throws InvalidUsernameException, InvalidPasswordException, SQLException, NamingException {
        attemptAuthenticate(database, username, password); // Throws appropriate errors on failure

        String usersQuery = "SELECT * FROM users WHERE username=?";
        PreparedStatement usersStatement = database.prepareStatement(usersQuery);
        usersStatement.setString(1, username);
        ResultSet usersQueryResult = usersStatement.executeQuery();

        if (!usersQueryResult.next()) {
            throw new InvalidUsernameException(); // Shouldn't happen normally
        }

        PrivateUserData userData;

        int userId = usersQueryResult.getInt("user_id");
        String email = usersQueryResult.getString("email");
        LocalDateTime createdAt = usersQueryResult.getTimestamp("created_at").toLocalDateTime();

        Profile.ProfileData profileData = null;
        if (!noProfile) profileData = Profile.getProfile(userId, database);
        return new PrivateUserData(userId, username, email, createdAt, profileData);
    }

    private static void attemptAuthenticate(Connection database, String username, String password)
            throws InvalidPasswordException, InvalidUsernameException, SQLException
    {
        int ret = Authenticator.authenticate(database, username, password);
        if (ret == Authenticator.INVALID_USERNAME) throw new InvalidUsernameException();
        else if (ret == Authenticator.INVALID_PASSWORD) throw new InvalidPasswordException();
    }
}
