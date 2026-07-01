import org.json.JSONObject;

import java.sql.*;
import java.time.LocalDateTime;

/**
 * The {@code Profile} class provides a static inner class {@code ProfileData} that represents
 * a user's profile data and includes methods for interacting with a database to retrieve and insert profile data.
 */
public class Profile {
    public static class ProfileData {
        public int userId, profileId;
        public String username, secondaryName, profilePictureURL;
        public LocalDateTime createdAt, updatedAt;

        /**
         * Constructs a ProfileData object with the specified parameters.
         *
         * @param userId the unique identifier for the user
         * @param profileId the unique identifier for the profile
         * @param username the primary name associated with the profile
         * @param secondaryName the secondary name or nickname associated with the profile
         * @param profilePictureURL the URL pointing to the profile picture
         * @param createdAt the timestamp indicating when the profile was created
         * @param updatedAt the timestamp indicating when the profile was last updated
         */
        public ProfileData(
                int userId,
                int profileId,
                String username,
                String secondaryName,
                String profilePictureURL,
                LocalDateTime createdAt,
                LocalDateTime updatedAt) {
            this.profilePictureURL = profilePictureURL;
            this.userId = userId;
            this.profileId = profileId;
            this.username = username;
            this.secondaryName = secondaryName;
            this.createdAt = createdAt;
            this.updatedAt = updatedAt;
        }

        public String toJSONString() {
            return new JSONObject()
                    .put("userId", userId)
                    .put("profileId", profileId)
                    .put("username", username)
                    .put("secondaryName", secondaryName)
                    .put("profilePictureURL", profilePictureURL)
                    .put("createdAt", createdAt.toString())
                    .put("updatedAt", updatedAt.toString()).toString();
        }
    }

    public static class ProfileExistsException extends Exception {}
    public static class ProfileDoesNotExistException extends Exception {}

    /**
     * Retrieves profile data for the specified user from the database.
     *
     * @param userId the unique identifier of the user whose profile data is to be retrieved
     * @param db a valid database connection instance
     * @return a ProfileData object containing the user's profile details if found, or null if an error occurs
     * @throws SQLDataException if no data is found for the specified user
     */
    public static ProfileData getProfile(int userId, Connection db) throws SQLException {
        String query = "SELECT * FROM profiles WHERE user_id=?";

        PreparedStatement stmt = db.prepareStatement(query);
        stmt.setInt(1, userId);
        ResultSet rs = stmt.executeQuery();

        if (rs.next()) {
            return new ProfileData(rs.getInt("user_id"),
                    rs.getInt("profile_id"),
                    rs.getString("username"),
                    rs.getString("secondary_name"),
                    rs.getString("profile_picture_url"),
                    rs.getTimestamp("created_at").toLocalDateTime(),
                    rs.getTimestamp("updated_at").toLocalDateTime());
        }

        return null;
    }

    /**
     * Retrieves profile data for the specified user from the database.
     *
     * @param username the username of the profile to be retrieved
     * @param db a valid database connection instance
     * @return a ProfileData object containing the user's profile details if found, or null if an error occurs
     * @throws SQLDataException if no data is found for the specified user
     */
    public static ProfileData getProfile(String username, Connection db) throws SQLException, ProfileDoesNotExistException {
        String query = "SELECT * FROM profiles WHERE username=?";

        PreparedStatement stmt = db.prepareStatement(query);
        stmt.setString(1, username);
        ResultSet rs = stmt.executeQuery();

        if (rs.next()) {
            return new ProfileData(rs.getInt("user_id"),
                    rs.getInt("profile_id"),
                    rs.getString("username"),
                    rs.getString("secondary_name"),
                    rs.getString("profile_picture_url"),
                    rs.getTimestamp("created_at").toLocalDateTime(),
                    rs.getTimestamp("updated_at").toLocalDateTime());
        }

        throw new ProfileDoesNotExistException();
    }

    /**
     * Inserts a new profile record into the database using the provided profile data.
     * @param userId userId to insert
     * @param username username to insert
     * @param secondaryName secondaryName to insert
     * @param profilePictureURL profilePictureURL to insert
     * @param db an active {@code Connection} object for the database
     * @throws SQLException if an error occurs during the database operation
     */
    public static void createProfile(int userId, String username, String secondaryName, String profilePictureURL, Connection db) throws SQLException, ProfileExistsException {
        String query = "INSERT INTO profiles (user_id, username, secondary_name, profile_picture_url) VALUES (?, ?, ?, ?)";

        PreparedStatement stmt = db.prepareStatement(query);
        stmt.setInt(1, userId);
        stmt.setString(2, username);
        stmt.setString(3, secondaryName);
        stmt.setString(4, profilePictureURL);

        if (stmt.executeUpdate() != 1) throw new ProfileExistsException();
    }

    /**
     * Updates an existing profile record in the database using the provided profile data.
     * @param data Data to be updated. If some parts are not updated, this should contain the old data for it
     * @param db an active {@code Connection} object for the database
     * @throws SQLException if an error occurs during the database operation
     */
    public static void updateProfile(ProfileData data, Connection db) throws SQLException, ProfileDoesNotExistException {
        String query = "UPDATE profiles SET secondary_name = ?, profile_picture_url = ?, updated_at = CURRENT_TIMESTAMP" +
                " WHERE username = ? AND user_id = ? AND profile_id = ?";

        PreparedStatement stmt = db.prepareStatement(query);
        stmt.setString(1, data.secondaryName);
        stmt.setString(2, data.profilePictureURL);
        stmt.setString(3, data.username);
        stmt.setInt(4, data.userId);
        stmt.setInt(5, data.profileId);

        if (stmt.executeUpdate() != 1) throw new ProfileDoesNotExistException();
    }
}
