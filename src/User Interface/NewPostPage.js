import React, { useState } from "react";
import Navbar from "./Navbar";
import "./NewPostPage.css";

export default function NewPostPage() {
  const [content, setContent] = useState("");
  const [eventQuery, setEventQuery] = useState("");
  const [clubQuery, setClubQuery] = useState("");
  const [locationQuery, setLocationQuery] = useState("");
  const [eventResults, setEventResults] = useState([]);
  const [selectedEvent, setSelectedEvent] = useState(null);
  const [loading, setLoading] = useState(false);
  const [successMessage, setSuccessMessage] = useState(null);
  const [createdPost, setCreatedPost] = useState(null);

  const handleEventSearch = async () => {
    setLoading(true);
    try {
      const queryParams = {};
      if (eventQuery) queryParams.event_name = eventQuery;
      if (clubQuery) queryParams.club_name = clubQuery;
      if (locationQuery) queryParams.event_place = locationQuery;
      queryParams.max_load = 10;

      const params = JSON.stringify(queryParams);

      const response = await fetch(
        `/UTMClubHub/EventSearchServlet?params=${encodeURIComponent(params)}`,
        {
          method: "POST",
          headers: {
            "Content-Type": "application/x-www-form-urlencoded",
          },
        }
      );

      if (!response.ok) {
        throw new Error("Failed to fetch events.");
      }

      const data = await response.json();
      console.log("Fetched events:", data);
      const parsedEvents = JSON.parse(data.data).map((event) =>
        JSON.parse(event)
      );
      setEventResults(parsedEvents);
    } catch (error) {
      console.error("Error fetching events:", error);
    }
    setLoading(false);
  };

  const handleSubmit = async (e) => {
    e.preventDefault();

    // Build the post data including the optional event details
    const postData = {
      content,
    };

    if (selectedEvent) {
      postData.event = {
        event_name: selectedEvent.event_name,
        club_name: selectedEvent.club_name,
        event_place: selectedEvent.event_place,
      };
    }

    console.log("Submitting post:", postData);

    try {
      const response = await fetch(`/UTMClubHub/NewPostServlet`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify(postData),
      });

      if (response.status === 401) {
        console.warn("User not logged in, redirecting to login.");
        window.location.href = "/UTMClubHub/login";
        return;
      }

      if (!response.ok) {
        throw new Error("Failed to create post.");
      }

      const data = await response.json();
      console.log("Post created successfully:", data);
      setSuccessMessage("Post made successfully!");
      setCreatedPost(data);
    } catch (error) {
      console.error("Error creating post:", error);
      setSuccessMessage("Failed to create post. Please try again.");
    }
  };

  return (
    <div>
      <Navbar />
      <div className="create-post-container">
        <h1>Create a New Post</h1>
        <form onSubmit={handleSubmit}>
          <div>
            <label>Content:</label>
            <textarea
              value={content}
              onChange={(e) => setContent(e.target.value)}
              required
            />
          </div>
          <button type="submit">Create Post</button>
        </form>

        {successMessage && (
          <p
            className={
              successMessage.includes("successfully") ? "success" : "error"
            }
          >
            {successMessage}
          </p>
        )}

        <h1>Search for an Event</h1>
        <div className="event-search-container">
          <label>Search for an Event:</label>
          <input
            type="text"
            placeholder="Event Name"
            value={eventQuery}
            onChange={(e) => setEventQuery(e.target.value)}
          />
          <input
            type="text"
            placeholder="Club Name"
            value={clubQuery}
            onChange={(e) => setClubQuery(e.target.value)}
          />
          <input
            type="text"
            placeholder="Location"
            value={locationQuery}
            onChange={(e) => setLocationQuery(e.target.value)}
          />
          <button type="button" onClick={handleEventSearch}>
            Search
          </button>
        </div>
        {loading && <p>Loading events...</p>}
        {eventResults.length > 0 && (
          <ul className="event-list">
            {eventResults.map((event) => (
              <li
                key={event.event_name}
                onClick={() => setSelectedEvent(event)}
              >
                {event.event_name} - {event.club_name} - {event.event_place}
              </li>
            ))}
          </ul>
        )}
        {selectedEvent && (
          <div className="selected-event">
            <h3>Selected Event</h3>
            <p>
              <strong>Event Name:</strong> {selectedEvent.event_name}
            </p>
            <p>
              <strong>Club Name:</strong> {selectedEvent.club_name}
            </p>
            <p>
              <strong>Description:</strong>{" "}
              {selectedEvent.event_description}
            </p>
            <p>
              <strong>📍 Location:</strong> {selectedEvent.event_place}
            </p>
            <p>
              <strong>🕒 Time:</strong> {selectedEvent.event_start} -{" "}
              {selectedEvent.event_end}
            </p>
            <p>
              <strong>🏷️ Tags:</strong> {selectedEvent.tags}
            </p>
          </div>
        )}
      </div>
    </div>
  );
}



