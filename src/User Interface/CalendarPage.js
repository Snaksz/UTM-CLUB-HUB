import React, { useState, useEffect } from "react";
import "./CalendarPage.css";

export default function CalendarPage() {
  const [currentDate, setCurrentDate] = useState(new Date());
  const [viewMode, setViewMode] = useState("month");
  const [filteredEvents, setFilteredEvents] = useState([]);
  const [selectedDate, setSelectedDate] = useState(null);

  const daysOfWeek = ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"];

  useEffect(() => {
    const fetchEvents = async () => {
      try {
        // Calculate date range for current and next month
        const currentDateObj = new Date(currentDate);
        const firstDayOfCurrentMonth = new Date(
          currentDateObj.getFullYear(),
          currentDateObj.getMonth(),
          1
        );
        const lastDayOfNextMonth = new Date(
          currentDateObj.getFullYear(),
          currentDateObj.getMonth() + 2,
          0
        );

        // Parameters to send to the servlet
        const params = {
          earliest_date: firstDayOfCurrentMonth.toISOString().split("T")[0], // YYYY-MM-DD
          latest_date: lastDayOfNextMonth.toISOString().split("T")[0],
          max_load: 100,
        };

        const response = await fetch("/UTMClubHub/EventSearchServlet", {
          method: "POST",
          headers: {
            "Content-Type": "application/x-www-form-urlencoded",
          },
          credentials: "include", // Include session cookies if needed
          body: new URLSearchParams({ params: JSON.stringify(params) }),
        });

        if (!response.ok) {
          console.error("HTTP error:", response.status, response.statusText);
          throw new Error("Failed to fetch events");
        }

        const data = await response.json();
        let eventsData;
        try {
          // First parse the outer array
          eventsData = JSON.parse(data.data);
          // Then parse each individual event string
          const parsedEvents = eventsData
            .map((eventStr) => {
              try {
                return JSON.parse(eventStr);
              } catch (e) {
                console.error("Error parsing event string:", eventStr, e);
                return null;
              }
            })
            .filter((event) => event !== null);

          // Map to formatted events with start/end times
          const formattedEvents = parsedEvents.map((event) => {
            const [startDate, startTime] = (event.event_start || "").split(" ");
            const [endDate, endTime] = (event.event_end || "").split(" ");

            return {
              event_date: startDate || "0000-00-00",
              event_name: event.event_name,
              description: event.event_description,
              start_time: startTime || "EOD",
              end_time: endTime || "EOD",
              location: event.event_place,
            };
          });

          setFilteredEvents(formattedEvents);
        } catch (parseError) {
          console.error("Error parsing data.data:", parseError);
          setFilteredEvents([]);
        }
      } catch (error) {
        console.error("Error fetching events:", error);
        setFilteredEvents([]);
      }
    };

    fetchEvents();
  }, [currentDate]);

  // Format time strings (e.g., "22:49:00" -> "10:49 PM")
  const formatTime = (timeString) => {
    if (!timeString || !timeString.includes(":")) return "N/A";
    const [hours, minutes] = timeString.split(":");
    const hour = parseInt(hours, 10);
    const period = hour >= 12 ? "PM" : "AM";
    const formattedHour = hour % 12 || 12;
    return `${formattedHour}:${minutes.substring(0, 2)} ${period}`;
  };

  // Helper functions for calendar generation
  const getDaysInMonth = (year, month) => new Date(year, month + 1, 0).getDate();

  const generateMonthCalendar = () => {
    const year = currentDate.getFullYear();
    const month = currentDate.getMonth();
    const daysInMonth = getDaysInMonth(year, month);
    const firstDay = new Date(year, month, 1).getDay();
    const weeks = [];
    let dayCounter = 1;

    for (let i = 0; i < 6; i++) {
      const week = [];
      for (let j = 0; j < 7; j++) {
        if (i === 0 && j < firstDay) {
          week.push(null);
        } else if (dayCounter > daysInMonth) {
          week.push(null);
        } else {
          week.push(dayCounter++);
        }
      }
      weeks.push(week);
    }
    return weeks;
  };

  const generateWeekCalendar = () => {
    const year = currentDate.getFullYear();
    const month = currentDate.getMonth();
    const day = currentDate.getDate();
    const firstDayOfWeek = new Date(year, month, day - currentDate.getDay());
    const week = [];

    for (let i = 0; i < 7; i++) {
      const date = new Date(firstDayOfWeek);
      date.setDate(firstDayOfWeek.getDate() + i);
      week.push(date.getDate());
    }
    return [week];
  };

  const generateDayCalendar = () => {
    const year = currentDate.getFullYear();
    const month = currentDate.getMonth();
    const day = currentDate.getDate();
    return [[day]];
  };

  const handlePrevious = () => {
    if (viewMode === "month") {
      setCurrentDate(
        new Date(currentDate.getFullYear(), currentDate.getMonth() - 1, 1)
      );
    } else if (viewMode === "week") {
      setCurrentDate(
        new Date(
          currentDate.getFullYear(),
          currentDate.getMonth(),
          currentDate.getDate() - 7
        )
      );
    } else if (viewMode === "day") {
      setCurrentDate(
        new Date(
          currentDate.getFullYear(),
          currentDate.getMonth(),
          currentDate.getDate() - 1
        )
      );
    }
  };

  const handleNext = () => {
    if (viewMode === "month") {
      setCurrentDate(
        new Date(currentDate.getFullYear(), currentDate.getMonth() + 1, 1)
      );
    } else if (viewMode === "week") {
      setCurrentDate(
        new Date(
          currentDate.getFullYear(),
          currentDate.getMonth(),
          currentDate.getDate() + 7
        )
      );
    } else if (viewMode === "day") {
      setCurrentDate(
        new Date(
          currentDate.getFullYear(),
          currentDate.getMonth(),
          currentDate.getDate() + 1
        )
      );
    }
  };

  const handleDateClick = (date) => {
    setSelectedDate(date);
  };

  const renderCalendar = () => {
    let calendarData;
    if (viewMode === "month") {
      calendarData = generateMonthCalendar();
    } else if (viewMode === "week") {
      calendarData = generateWeekCalendar();
    } else {
      calendarData = generateDayCalendar();
    }

    const eventDates = filteredEvents.map((event) => event.event_date);

    return (
      <div className="calendar-grid">
        {/* Day-of-week headers */}
        {daysOfWeek.map((day) => (
          <div key={day} className="calendar-day-name">
            {day}
          </div>
        ))}
        {/* Calendar cells */}
        {calendarData.map((week, i) =>
          week.map((day, j) => {
            if (!day) {
              return <div key={`${i}-${j}`} className="calendar-day empty" />;
            }

            const dateString = `${currentDate.getFullYear()}-${String(
              currentDate.getMonth() + 1
            ).padStart(2, "0")}-${String(day).padStart(2, "0")}`;

            return (
              <div
                key={`${i}-${j}`}
                className={`calendar-day ${
                  eventDates.includes(dateString) ? "event-day" : ""
                }`}
                onClick={() => handleDateClick(dateString)}
              >
                {day}
              </div>
            );
          })
        )}
      </div>
    );
  };

  // Filter events for the selected date (if any)
  const eventsToDisplay = selectedDate
    ? filteredEvents.filter((event) => event.event_date === selectedDate)
    : filteredEvents;

  return (
    <div className="calendar-container">
      <div className="calendar-header">
        <button onClick={handlePrevious}>&lt;</button>
        <h1>
          {currentDate.toLocaleString("default", { month: "long" })}{" "}
          {currentDate.getFullYear()}
        </h1>
        <button onClick={handleNext}>&gt;</button>
      </div>
      <div className="view-selector">
        <button
          className={viewMode === "month" ? "active" : ""}
          onClick={() => setViewMode("month")}
        >
          Month
        </button>
        <button
          className={viewMode === "week" ? "active" : ""}
          onClick={() => setViewMode("week")}
        >
          Week
        </button>
        <button
          className={viewMode === "day" ? "active" : ""}
          onClick={() => setViewMode("day")}
        >
          Day
        </button>
      </div>

      {renderCalendar()}

      <div className="events-table-container">
        <h2>{selectedDate ? `Events on ${selectedDate}` : "Upcoming Events"}</h2>
        <table className="events-table">
          <thead>
            <tr>
              <th>Date</th>
              <th>Event</th>
              <th>Description</th>
              <th>Time</th>
              <th>Location</th>
            </tr>
          </thead>
          <tbody>
            {eventsToDisplay.map((event, index) => (
              <tr key={index}>
                <td>{event.event_date}</td>
                <td>{event.event_name}</td>
                <td>{event.description}</td>
                <td>
                  {formatTime(event.start_time)} - {formatTime(event.end_time)}
                </td>
                <td>{event.location}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}