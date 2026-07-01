import java.util.ArrayList;
import java.util.List;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

/**
 * The Post class models a social media post to be displayed on a user's feed.
 * Each post can contain comments and is subject to moderation before being shown to other users.
 * Posts also track metadata such as likes, timestamps, and visibility settings.
 */
public class Post {

    /** Unique identifier for the post. */
    int postId;

    /** Identifier for the user who created the post. */
    protected int ownerId;

    /** List of tags associated with the post for categorization or filtering. */
    protected ArrayList<String> tags;

    /** List of comments attached to the post. */
    protected ArrayList<Comment> comments;

    /** Timestamps for the event time, time posted, and last modification time. */
    protected LocalDateTime eventTime, timePosted, timeModified;

    /** Tracks the number of likes and comments on the post. */
    protected int likes, commentCount;

    /** Controls the visibility of the post and its comments, and whether comments are restricted. */
    protected boolean postVisible, commentsVisible, restrictComments;

    /** HTML code or content to render the post's body in the user interface. */
    protected String content;

    /** Image URLs associated with the post */
    protected String imageUrls;

    /**
     * Constructs a new Post object with default properties. Initializes lists for tags and comments,
     * and sets the post's initial state as invisible, with zero likes and comments.
     *
     * @param postId   Unique identifier for the post.
     * @param ownerId  Identifier for the user who created the post.
     * @param content  The content of the post.
     */
    public Post(int postId, int ownerId, String content) {
        this(postId, ownerId, content, null, null, null);
    }

    /**
     * Constructs a new Post object with additional metadata.
     *
     * @param postId      Unique identifier for the post.
     * @param ownerId     Identifier for the user who created the post.
     * @param content     The content of the post.
     * @param imageUrls   The image URLs associated with the post.
     * @param timePosted  The time the post was created. If null, defaults to current time.
     * @param timeModified The time the post was last modified. If null, defaults to current time.
     */
    public Post(int postId, int ownerId, String content, String imageUrls, LocalDateTime timePosted, LocalDateTime timeModified) {
        this.postId = postId;
        this.ownerId = ownerId;
        this.content = content;
        this.imageUrls = imageUrls;
        this.tags = new ArrayList<>();
        this.comments = new ArrayList<>();
        this.likes = 0;
        this.commentCount = 0;
        this.eventTime = null;
        this.timePosted = (timePosted != null) ? timePosted : LocalDateTime.now();
        this.timeModified = (timeModified != null) ? timeModified : LocalDateTime.now();
        this.commentsVisible = false;
        this.restrictComments = false;
        this.postVisible = false;
    }

    /**
     * Registers a 'like' from the specified user by incrementing the like counter,
     * provided that the user hasn't already liked the post. This method interacts with the database
     * to track user likes.
     *
     * @param userId The ID of the user liking the post.
     */
    public void likePost(int userId, int commentId, Connection database) {
        String query = "SELECT * FROM likes WHERE user_id=? AND post_id=?";
        try (PreparedStatement stmt = database.prepareStatement(query)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, postId);
            ResultSet rs = stmt.executeQuery();

            if (!rs.next()) {
                likes++;
                String insertQuery = "INSERT INTO likes(user_id, post_id, comment_id, created_at) VALUES(?, ?, ?, ?)";
                try (PreparedStatement stmt2 = database.prepareStatement(insertQuery)) {
                    stmt2.setInt(1, userId);
                    stmt2.setInt(2, postId);
                    stmt2.setInt(3, commentId);
                    stmt2.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
                    stmt2.executeUpdate();
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * Edits the post content and updates the modification timestamp.
     *
     * @param newBody  The new content for the post.
     * @param database The database connection for updating the content.
     */
    public void editPost(String newBody, Connection database) {
        this.content = newBody;
        this.timeModified = LocalDateTime.now();
        String query = "UPDATE posts SET content=?, time_modified=? WHERE post_id=?";
        try (PreparedStatement stmt = database.prepareStatement(query)) {
            stmt.setString(1, newBody);
            stmt.setTimestamp(2, Timestamp.valueOf(timeModified));
            stmt.setInt(3, postId);
            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected == 0) {
                throw new SQLException("Unable to update post.");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * Sets the restriction status for comments on this post.
     *
     * @param restrict Whether to restrict comments (true) or allow them (false).
     */
    public void setRestrictComments(boolean restrict) {
        this.restrictComments = restrict;
    }

    /**
     * Retrieves the most recent comments on this post, up to the specified number.
     *
     * @param numComments The maximum number of comments to retrieve.
     * @param database    The database connection.
     * @return A list of comments sorted by most recent.
     */
    public List<Comment> getComments(int numComments, Connection database) {
        String query = "SELECT content FROM comments WHERE post_id = ? ORDER BY created_at DESC LIMIT ?";
        try (PreparedStatement stmt = database.prepareStatement(query)) {
            stmt.setInt(1, postId);
            stmt.setInt(2, numComments);
            ResultSet rs = stmt.executeQuery();
            List<Comment> newComments = new ArrayList<>();
            while (rs.next()) {
                newComments.add(new Comment(rs.getString("content")));
            }
            return newComments;
        } catch (SQLException e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public void addPost(int userId, String content, String imageUrls, Connection database) {
        String query = "INSERT INTO posts(post_id, user_id, content, image_urls) VALUES(?, ?, ?, ?)";
        try (PreparedStatement stmt = database.prepareStatement(query)) {
            stmt.setInt(1, postId);
            stmt.setInt(2, userId);
            stmt.setString(3, content);
            stmt.setString(4, imageUrls);
            int worked = stmt.executeUpdate();

            if (worked == 0){ throw new SQLException("Unable to add post."); }

        } catch (SQLException e) { e.printStackTrace(); }
    }

    /** Getters for various post attributes. */
    public int getPostId() { return postId; }
    public int getOwnerId() { return ownerId; }
    public String getContent() { return content; }
    public String getImageUrls() { return imageUrls; }
    public LocalDateTime getTimePosted() { return timePosted; }
    public LocalDateTime getTimeModified() { return timeModified; }
    public int getLikes() { return likes; }
    public int getCommentCount() { return commentCount; }
    public boolean isPostVisible() { return postVisible; }
    public boolean isCommentsVisible() { return commentsVisible; }
}

