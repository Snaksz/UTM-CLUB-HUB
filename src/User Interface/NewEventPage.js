import React, { useState } from "react";
import Navbar from "./Navbar";
// import "./NewEventPage.css";

export default function NewEventPage() {
  const [eventName, setEventName] = useState("");
  const [eventDescription, setEventDescription] = useState("");
  const [eventPlace, setEventPlace] = useState("");
  const [eventStart, setEventStart] = useState("");
  const [eventEnd, setEventEnd] = useState("");
  const [tags, setTags] = useState("");
  const [successMessage, setSuccessMessage] = useState(null);

  const formatDateTime = (datetime) => {
    if (!datetime) return "";
    const [date, time] = datetime.split("T"); // Split date and time
    return `${date} ${time}:00`; // Ensure 'YYYY-MM-DD HH:mm:ss' format
  };

  const handleSubmit = async (e) => {
    e.preventDefault();

    const eventData = {
      event_name: eventName,
      event_description: eventDescription,
      event_place: eventPlace,
      event_start: formatDateTime(eventStart),
      event_end: formatDateTime(eventEnd),
      tags: tags.split(",").map(tag => tag.trim()),
    };

    const encodedBody = `params=${encodeURIComponent(JSON.stringify(eventData))}`;
    console.log("📢 Encoded Request Body:", encodedBody);

    try {
      const response = await fetch(`/UTMClubHub/AddEventServlet`, {
        method: "POST",
        headers: {
          "Content-Type": "application/x-www-form-urlencoded",
        },
        body: encodedBody,
      });

      const data = await response.json();
      console.log("📢 Server Response:", data);

      if (response.status === 401) {
        console.warn("User not logged in, redirecting to login.");
        window.location.href = "/UTMClubHub/login";
        return;
      }

      if (!response.ok) {
        throw new Error(data.message || "Failed to create event.");
      }

      setSuccessMessage("Event created successfully!");
      setEventName("");
      setEventDescription("");
      setEventPlace("");
      setEventStart("");
      setEventEnd("");
      setTags("");
    } catch (error) {
      console.error("❌ Error creating event:", error);
      setSuccessMessage("Failed to create event. Please try again.");
    }
  };

  return (
    <div>
      <Navbar />
      <div className="create-event-container">
        <h1>Create a New Event</h1>
        <form onSubmit={handleSubmit}>
          <label>Event Name:</label>
          <input type="text" value={eventName} onChange={(e) => setEventName(e.target.value)} required />

          <label>Description:</label>
          <textarea value={eventDescription} onChange={(e) => setEventDescription(e.target.value)} required />

          <label>Location:</label>
          <input type="text" value={eventPlace} onChange={(e) => setEventPlace(e.target.value)} required />

          <label>Start Time:</label>
          <input type="datetime-local" value={eventStart} onChange={(e) => setEventStart(e.target.value)} required />

          <label>End Time:</label>
          <input type="datetime-local" value={eventEnd} onChange={(e) => setEventEnd(e.target.value)} required />

          <label>Tags (comma-separated):</label>
          <input type="text" value={tags} onChange={(e) => setTags(e.target.value)} />

          <button type="submit">Create Event</button>
        </form>
        {successMessage && (
          <p className={successMessage.includes("successfully") ? "success" : "error"}>
            {successMessage}
          </p>
        )}
      </div>
    </div>
  );
}