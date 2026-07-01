import React from "react";
import "./Navbar.css";
import { Link } from "react-router-dom";
import logo from "./club_hub_logo.png"; // Adjust the path to match your logo location
import { FaHome, FaCompass, FaPen, FaCalendarAlt, FaUser, FaPlus } from "react-icons/fa"; // Import icons

function Navbar() {
  return (
    <nav className="navbar">
      {/* Logo Section */}
      <Link to="/UTMClubHub/" className="logo">
        <img src={logo} alt="UTM Club Hub Logo" className="logo-image" />
        <span className="logo-text">UTMClubHub</span>
      </Link>

      {/* Navigation Links */}
      <ul className="nav-list">
        <li className="nav-item">
          <Link to="/UTMClubHub/">
            <FaHome className="nav-icon" /> Home
          </Link>
        </li>
        <li className="nav-item">
          <Link to="/UTMClubHub/feed">
            <FaCompass className="nav-icon" /> Explore
          </Link>
        </li>
        <li className="nav-item">
          <Link to="/UTMClubHub/new-post">
            <FaPen className="nav-icon" /> Create Post
          </Link>
        </li>
        <li className="nav-item">
          <Link to="/UTMClubHub/new-event">
            <FaPlus className="nav-icon" /> Create Event
          </Link>
        </li>
        <li className="nav-item">
          <Link to="/UTMClubHub/calendar">
            <FaCalendarAlt className="nav-icon" /> Calendar
          </Link>
        </li>
        <li className="nav-item">
          <Link to="/UTMClubHub/login">
            <FaUser className="nav-icon" /> Account
          </Link>
        </li>
      </ul>
    </nav>
  );
}

export default Navbar;
