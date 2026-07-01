import React, { useState, useEffect } from "react";
import Post from "./Post";
import Navbar from "./Navbar";
import "./Explore.css";

export default function Explore() {
  const [posts, setPosts] = useState([]);
  const [recommendedPosts, setRecommendedPosts] = useState([]);
  const [loading, setLoading] = useState(false);
  const [page, setPage] = useState(1);
  const [throwerrormsg, setThrowErrorMsg] = useState(0);
  const [username, setUsername] = useState("");
  const pageSize = 3;
  const recommendedPageSize = 3;

  useEffect(() => {
    const checkSession = async () => {
      try {
        const response = await fetch("/UTMClubHub/FeedServlet", {
          method: "GET",
          credentials: "include",
        });

        if (response.status === 401) {
          window.location.href = "/UTMClubHub/login";
          return;
        }

        const data = await response.json();
        if (data.username) {
          setUsername(data.username);
          fetchPosts();
          fetchRecommendedPosts();
        }
      } catch (error) {
        console.error("Error checking session:", error);
        window.location.href = "/UTMClubHub/login";
      }
    };

    checkSession();
  }, []);

  const fetchPosts = () => {
    setLoading(true);

    fetch(`/UTMClubHub/FeedServlet`, {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      credentials: "include",
      body: new URLSearchParams({
        page: page,
        size: pageSize,
      }),
    })
      .then((response) => {
        if (!response.ok) throw new Error("Failed to fetch posts");
        return response.json();
      })
      .then((data) => {
        if (data.length > 0) {
          setPosts((prevPosts) => [...prevPosts, ...data]);
          setPage((prevPage) => prevPage + 1);
        }
        setLoading(false);
      })
      .catch((error) => {
        console.error("Error fetching posts:", error);
        setLoading(false);
      });
  };

  const fetchRecommendedPosts = () => {
    fetch(`/UTMClubHub/RecommendedServlet`, {
      method: "POST",
      credentials: "include",
      headers: {
        "Content-Type": "application/x-www-form-urlencoded",
      },
      body: new URLSearchParams({
        top_n: recommendedPageSize,
      }),
    })
      .then((response) => {
        if (!response.ok) throw new Error("Failed to fetch recommended posts");
        return response.json();
      })
      .then((data) => {
        setRecommendedPosts(data);
      })
      .catch((error) => {
        console.error("Error fetching recommended posts:", error);
      });
  };

  const handleRecommendedClick = (postId) => {
    window.location.href = `/UTMClubHub/post/${postId}`;
  };

  const filteredRecommendations = recommendedPosts.filter(
    (recPost) => !posts.some((feedPost) => feedPost.post_id === recPost.post_id)
  );

  return (
    <div className="explore-root">
      <Navbar />
      <div className="explore-container">
        <div className="post-list">
          {posts.map((post) => (
            <div key={post.post_id} className="post-item">
              <div className="post-content">
                <Post post_data={post} showImage={false} />
              </div>
            </div>
          ))}

          {throwerrormsg === 1 && (
            <div className="error-message">
              <h3>Daily Scroll Limit Reached</h3>
              <p>Time to tackle those pending assignments! Come back tomorrow.</p>
            </div>
          )}

          {loading && <p className="loading-text">Loading posts...</p>}
        </div>

        {!loading && posts.length > 0 && (
          <div className="load-more-container">
            <button
              onClick={fetchPosts}
              disabled={loading}
              className="load-more-btn"
            >
              Load More Clubs
            </button>
          </div>
        )}
      </div>

      <div className="recommended-posts">
        <h3>Recommended Posts</h3>

        <button onClick={fetchRecommendedPosts} className="load-more-btn">
          🔁 Refresh Recommendations
        </button>

        {filteredRecommendations.length > 0 ? (
          filteredRecommendations.map((post) => (
            <div
              key={post.post_id}
              className="recommended-post"
              onClick={() => handleRecommendedClick(post.post_id)}
            >
              <a
                className="recommended-post-title"
                href={`/UTMClubHub/post/${post.post_id}`}
                onClick={(e) => e.stopPropagation()}
              >
                {post.content.length > 100
                  ? post.content.slice(0, 100) + "..."
                  : post.content}
              </a>
              <div className="recommended-post-meta">
                Posted by: <strong>{post.username}</strong>
              </div>
            </div>
          ))
        ) : (
          <p>No new recommendations. Try liking some new posts!</p>
        )}
      </div>
    </div>
  );
}
