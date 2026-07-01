import React, { useState, useEffect } from "react";
import parse from "html-react-parser";
import { FaHeart, FaComment, FaFlag } from "react-icons/fa";
import "./Post.css";

const Post = ({ post_data }) => {
  const [liked, setLiked] = useState(post_data.is_liked);
  const [likeCount, setLikeCount] = useState(post_data.like_count);
  const [loading, setLoading] = useState(false);
  const [showComments, setShowComments] = useState(false);
  const [newComment, setNewComment] = useState("");
  const [successMessage, setSuccessMessage] = useState("");
  const [comments, setComments] = useState([]);

  useEffect(() => {
    if (showComments) {
      fetch(`/UTMClubHub/GetCommentsServlet?post_id=${post_data.post_id}`)
        .then((response) => response.json())
        .then((data) => setComments(data.comments))
        .catch((error) => console.error("Error fetching comments:", error));
    }
  }, [showComments]);

  const handleLike = async () => {
    if (loading) return;
    setLoading(true);

    try {
      const response = await fetch("/UTMClubHub/LikeServlet", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          post_id: post_data.post_id,
          like: !liked,
        }),
      });

      if (!response.ok) {
        throw new Error("Failed to toggle like");
      }

      const data = await response.json();
      setLiked(data.status === "liked");
      setLikeCount(data.like_count);
    } catch (error) {
      console.error("Error toggling like:", error);
    } finally {
      setLoading(false);
    }
  };

  const handleCommentSubmit = async () => {
    if (!newComment.trim()) return;

    try {
      const response = await fetch("/UTMClubHub/NewCommentServlet", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          post_id: post_data.post_id,
          content: newComment,
        }),
      });

      if (!response.ok) {
        throw new Error("Failed to submit comment");
      }

      setSuccessMessage("Comment added successfully!");
      setNewComment("");
      // Refresh the comment list
      fetch(`/UTMClubHub/GetCommentsServlet?post_id=${post_data.post_id}`)
        .then((response) => response.json())
        .then((data) => setComments(data.comments))
        .catch((error) => console.error("Error fetching updated comments:", error));
    } catch (error) {
      setSuccessMessage("Failed to add comment");
      console.error(error);
    }
  };

  const handleReport = async () => {
    try {
      const response = await fetch("/UTMClubHub/ReportServlet", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          post_id: post_data.post_id,
        }),
      });

      if (response.ok) {
        alert("Post reported successfully!");
      }
    } catch (error) {
      console.error("Error reporting post:", error);
    }
  };

  return (
    <div className="post-container">
      {/* Header Section */}
      <div className="post-header">
        <div className="post-user-info">
          <span className="post-username">{post_data.username}</span>
          <span className="post-created-at">
            {new Date(post_data.created_at).toLocaleString()}
          </span>
        </div>
      </div>

      {/* Media Section */}
      {/* <div className="media-section">
        {post_data.image_urls && post_data.image_urls.split(",").length > 0 ? (
          <div className="post-images">
            {post_data.image_urls.split(",").map((url, index) => (
              <img
                key={index}
                src={url.trim()}
                alt="No Media Attached!"
                className="post-image"
              />
            ))}
          </div>
        ) : (
          <div className="no-media">No Media!</div>
        )}
      </div> */}

      {/* Text Content */}
      <div className="post-content">{parse(post_data.content)}</div>

      {/* Action Buttons */}
      <div className="post-actions">
        <button
          className={`like-button ${liked ? "liked" : ""}`}
          onClick={handleLike}
          disabled={loading}
        >
          <FaHeart className="icon" /> {likeCount}
        </button>
        <button
          className="comment-button"
          onClick={() => setShowComments(!showComments)}
        >
          <FaComment className="icon" /> {comments.length}
        </button>
        <button className="report-button" onClick={handleReport}>
          <FaFlag className="icon" /> Report
        </button>
      </div>

      {/* Comments Section */}
      {showComments && (
        <div className="comment-section">
          <h3>Comments</h3>
          <div className="comment-list">
            {comments.map((comment, index) => (
              <div key={index} className="comment">
                <strong>{comment.username}</strong>: {comment.text}
              </div>
            ))}
          </div>
          <div className="comment-input">
            <textarea
              value={newComment}
              onChange={(e) => setNewComment(e.target.value)}
              placeholder="Write a comment..."
              rows="2"
            />
            <button onClick={handleCommentSubmit}>Post</button>
          </div>
          {successMessage && <p className="success-message">{successMessage}</p>}
        </div>
      )}
    </div>
  );
};

export default Post;