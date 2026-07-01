import React, { useEffect } from "react";
import { Link } from 'react-router-dom';
import Navbar from "./Navbar";
import "./Home.css";

export default function Home() {
  useEffect(() => {
    // document.body.style.background = "linear-gradient(to bottom, #f0f4ff, #ffffff)";
    // return () => {
    //   document.body.style.background = "";
    // };

    document.body.style.backgroundColor = "#f8faff";
    return () => {
       document.body.style.backgroundColor = "";
    };

  }, []);

  return (
    // mainsection-container wraps everything
    <div className="mainsection-container">
      {/*Added Navbar component  */}
      <Navbar />

      {/* Hero Section */}
      <div className="hero-section">
        <div className="hero-content">
          <div className="hero-text">
            {/* h1 */}
            <h1 className="mainheader">UTM Club Hub</h1>
            <p className="hero-tagline">
              Your Central Platform for Campus Connections & Student Life
            </p>
            <p className="hero-description">
              Discover, engage, and grow with 100+ student organizations at University of Toronto Mississauga.
              Find your community, manage events, and enhance your university experience.
            </p>
            {/* This Link component now has its import */}
            <Link to="/UTMClubHub/feed" className="hero-cta-button">Explore Posts</Link> {/* Changed to */}
          </div>
          <img
            src="/UTMClubHub/images/1.jpg"
            alt="UTM students collaborating"
            className="hero-image"
          />
        </div>
        {/* <div className="hero-shape-divider"></div> */}
      </div>

      {/* Container for centered content sections */}
      <div className="mainsection">
        {/* Value Proposition Section */}
        <div className="value-section">
          <h2 className="section-title">Why UTM Club Hub?</h2>
          <div className="value-cards">
            <div className="value-card">
              <div className="value-icon">🌐</div>
              <h3>Comprehensive Directory</h3>
              <p>
                Access every registered student organization in one place -
                from academic societies to cultural groups and special interest clubs.
                Updated in real-time with new opportunities.
              </p>
            </div>
            <div className="value-card">
              <div className="value-icon">📅</div>
              <h3>Smart Event Management</h3>
              <p>
                Sync with your academic calendar, receive personalized recommendations,
                and get reminders for deadlines and events. Never miss an opportunity!
              </p>
            </div>
            <div className="value-card">
              <div className="value-icon">🤝</div>
              <h3>Community Building</h3>
              <p>
                Connect with like-minded students through discussion forums,
                direct messaging, and collaborative projects. Build your network!
              </p>
            </div>
          </div>
        </div>

        {/* Feature Highlights */}
        <div className="feature-section-wrapper">
           <div className="feature-section">
              <div className="feature-content">
                 <div className="feature-images">
                    <img
                       src="/UTMClubHub/images/2.jpg" // Ensure this path is correct
                       alt="Student engagement on campus"
                       className="feature-image-stacked"
                    />
                    <img
                       src="/UTMClubHub/images/3.png" // Ensure this path is correct
                       alt="Campus club activities"
                       className="feature-image-stacked"
                    />
                    <img
                       src="/UTMClubHub/images/4.jpg" // Ensure this path is correct
                       alt="Students studying together"
                       className="feature-image-stacked"
                    />
                 </div>
                 <div className="feature-text">
                    <div className="title-container">
                       <h2 className="section-title">Transform Your Campus Experience</h2>
                    </div>
                    <div className="feature-list">
                       <div className="feature-item">
                          <h4>Personalized Dashboard</h4>
                          <p>
                             Track your club memberships, event RSVPs, and leadership roles
                             in one centralized interface with customizable widgets and themes.
                          </p>
                       </div>
                       <div className="feature-item">
                          <h4>Club Analytics</h4>
                          <p>
                             Student organizations get access to membership insights,
                             event performance metrics, and engagement tools to grow their community.
                          </p>
                       </div>
                       <div className="feature-item">
                          <h4>Mobile Optimization</h4>
                          <p>
                             Full functionality on any device - update your profile,
                             check event details, or message members on the go with our dedicated app.
                          </p>
                       </div>
                       <div className="feature-item">
                          <h4>Integrated Calendar</h4>
                          <p>
                             Sync all your academic and extracurricular commitments in one place
                             with color-coding and smart scheduling suggestions.
                          </p>
                       </div>
                    </div>
                 </div>
              </div>
           </div>
        </div> {/* End feature-section-wrapper */}


        {/* Guide Section */}
        <div className="guide-container">
          <h2 className="quickstart">Your Campus Life Toolkit</h2>
          <p className="intro" style={{ textAlign: 'center', maxWidth: '800px', margin: '0 auto 40px' }}>
            Maximize your UTM experience with these essential features designed to help you
            connect, grow, and succeed during your university journey.
          </p>

          <section className="guide-section enhanced">
            <h3>📌 Personalized Discovery</h3>
            <p>
              Our smart algorithm suggests clubs and events based on:
            </p>
            <ul>
              <li>Your academic program and interests</li>
              <li>Friends' memberships and recommendations</li>
              <li>Campus event attendance history</li>
              <li>Your skills and development goals</li>
            </ul>
          </section>

          <section className="guide-section enhanced">
            <h3>📈 Leadership Development</h3>
            <p>
              Grow beyond membership through:
            </p>
            <ul>
              <li>Club executive position listings</li>
              <li>Workshop calendar for skill development</li>
              <li>Mentorship program matching</li>
              <li>Volunteer opportunity tracking</li>
            </ul>
          </section>

          <section className="guide-section enhanced">
            <h3>🗓 Intelligent Calendar</h3>
            <p>
              More than just scheduling - our calendar helps you:
            </p>
            <ul>
              <li>Visualize time commitments with color-coding</li>
              <li>Export schedules to academic planners</li>
              <li>Set preparation reminders for events</li>
              <li>Track your extracurricular involvement</li>
            </ul>
          </section>

          <section className="guide-section enhanced">
            <h3>🔍 Advanced Search</h3>
            <p>
              Find exactly what you need with:
            </p>
            <ul>
              <li>Filters by club type, commitment level, and meeting times</li>
              <li>Saved search profiles for different interests</li>
              <li>Collaborative search with friends</li>
              <li>Accessibility filters for inclusive participation</li>
            </ul>
          </section>
        </div> {/* End guide-container */}


        {/* Optional CTA Section */}
        {/*
        <div className="cta-section-wrapper">
          <div className="cta-section">
             <h2 className="cta-title">Ready to Get Involved?</h2>
             <p className="cta-text">Join UTM Club Hub today and start exploring the vibrant student life at UTM!</p>
             <div className="cta-buttons">
                <button className="cta-button primary">Sign Up Now</button>
                <button className="cta-button secondary">Browse Clubs</button>
             </div>
             <p className="cta-note">Already a member? <a href="/login">Log In</a></p>
          </div>
        </div>
        */}

      </div> {/* End mainsection */}
    </div> // End mainsection-container
  );
}