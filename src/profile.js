import React, { useState, useEffect } from 'react';
import './profile.css';
import ImageSubmissionForm from "./image_submit_form.js";

const Profile = () => {
  const [profile, setProfile] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    const fetchProfileData = async () => {
      try {
        const response = await fetch('/UTMClubHub/ProfilesServlet', {
          method: 'GET',
          credentials: 'include',
        });
        const response_picture = await fetch('/UTMClubHub/FileServlet?type=PROFILE_PICTURE', {
          method: 'GET',
          credentials: 'include',
        });
        if (!response.ok || !response_picture.ok) {
          throw new Error(`HTTP error! status: ${response.status}`);
        }
        const blob = await response_picture.blob();
        const jsonResponse = await response.json();

        const imageUrl = URL.createObjectURL(blob);
        const profileData = {
          ...jsonResponse,
          profilePictureURL: imageUrl,
        };

        setProfile(profileData);
      } catch (err) {
        setError(err.message);
      } finally {
        setLoading(false);
      }
    };

    fetchProfileData();
  }, []);

  if (loading) return <p>Loading...</p>;
  if (error) return <p>Error: {error}</p>;

  return (
    <div className="profileContainer">
      {profile && (
        <div className="profileCard">
          <img
            src={profile.profilePictureURL}
            alt={`${profile.username}'s profile`}
            className="profileImage"
          />
          <h1 className="profileUsername">{profile.username}</h1>
          <h2 className="profileSecondaryName">{profile.secondaryName}</h2>

          {/* About Me Section */}
          <div className="profileSection">
            <h3>About Me</h3>
            <p>
              Welcome to my profile! I'm passionate about technology and enjoy working on
              innovative projects. Feel free to explore my profile and connect with me.
            </p>
          </div>

          {/* Combined Forms */}
          <div className="profileForms">
            <div className="formContainer">
              <ImageSubmissionForm />
            </div>
            <div className="formContainer">
              <UserHandleForm />
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

const UserHandleForm = () => {
  const [handle, setHandle] = useState("");
  const [message, setMessage] = useState("");

  const handleSubmit = async (e) => {
    e.preventDefault(); // Prevent page refresh
    if (handle.trim() === "") {
      setMessage("Secondary name cannot be empty.");
      return;
    }
    try {
      const response = await fetch('/UTMClubHub/ProfilesServlet', {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({ secondaryName: handle }),
      });
      if (!response.ok) {
        throw new Error(`Error: ${response.status}`);
      }
      setMessage(`User handle "${handle}" submitted successfully!`);
      setHandle(""); // Clear the input field
    } catch (error) {
      setMessage(`Failed to submit handle: ${error.message}`);
    }
  };

  return (
    <form onSubmit={handleSubmit}>
      <label htmlFor="handle">Enter New User Handle:</label>
      <input
        type="text"
        id="handle"
        value={handle}
        onChange={(e) => setHandle(e.target.value)}
        placeholder="e.g., The Free Encyclopedia"
      />
      <button type="submit">Submit</button>
      {message && <p className="message">{message}</p>}
    </form>
  );
};

export default Profile;