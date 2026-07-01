import React from "react";
import {
    BrowserRouter as Router,
    Routes,
    Route,
} from "react-router-dom";
import Login from "./login";
import Register from "./register";
import Explore from "./User Interface/Explore";
import Search from "./User Interface/Search";
import CalendarPage from "./User Interface/CalendarPage";
import Home from "./User Interface/Home";
import NewPostPage from "./User Interface/NewPostPage";
import Profile from "./profile";
import Navbar from "./User Interface/Navbar"
import NewEventPage from "./User Interface/NewEventPage"

function App() {
    return (
        <Router>
            <Routes basename="/UTMClubHub">
                <Route exact path="/UTMClubHub/" element={<div><Navbar /><Home /></div>} />
                <Route path="/UTMClubHub/feed" element={<div><Navbar /><Explore /></div>} />
                <Route path="/UTMClubHub/login" element={<div><Navbar /><Login /></div>} />
                <Route path="/UTMClubHub/register" element={<div><Navbar /><Register /></div>} />
                <Route path="/UTMClubHub/search" element={<div><Navbar /><Search /></div>} />
                <Route path="/UTMClubHub/calendar" element={<div><Navbar /><CalendarPage /></div>} />
                <Route path="/UTMClubHub/new-post" element={<div><Navbar /><NewPostPage /></div>} />
                <Route path="/UTMClubHub/profile" element={<div><Navbar /><Profile /></div>} />
                <Route path="/UTMClubHub/new-event" element={<div><Navbar /><NewEventPage /></div>} />
            </Routes>
        </Router>
    );
}

export default App;
