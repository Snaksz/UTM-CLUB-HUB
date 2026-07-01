import React, { useState, useEffect } from "react";
import "./login.css";

const Login = () => {
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [errorMessage, setErrorMessage] = useState("");

  useEffect(() => {
    // Set login page background
    document.body.style.background = "linear-gradient(135deg, #6a11cb, #2575fc)";
    document.body.style.overflow = "hidden"; // Prevent scrolling due to dots

    // Cleanup function to reset background
    return () => {
      document.body.style.background = "white";
      document.body.style.overflow = "auto";
    };
  }, []);

  const validateInputs = () => {
    if (username.length < 5 || username.length > 32) {
      setErrorMessage("Username must be between 5 and 32 characters.");
      return false;
    }

    if (password.length < 5 || password.length > 32) {
      setErrorMessage("Password must be between 5 and 32 characters.");
      return false;
    }

    setErrorMessage("");
    return true;
  };

  return (
    <div className="login-page">
      {/* Moving Dots */}
      <div className="dots">
        {[...Array(50)].map((_, i) => (
          <span key={i} className="dot"></span>
        ))}
      </div>

      {/* Login Form */}
      <div className="login-container">
        <h2>Login</h2>
        <form className="login-form" action="/UTMClubHub/LoginServlet" method="POST">
          <div className="form-group-username">
            <label htmlFor="username">Username:</label>
            <input
              type="text"
              id="username"
              name="username"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              placeholder="Enter your username"
              className={username.length < 5 || username.length > 32 ? "invalid" : ""}
              required
            />
          </div>
          <div className="form-group-password">
            <label htmlFor="password">Password:</label>
            <input
              type="password"
              id="password"
              name="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Enter your password"
              className={password.length < 5 || password.length > 32 ? "invalid" : ""}
              required
            />
          </div>
          {errorMessage && <p className="error">{errorMessage}</p>}
      
          <button type="submit">Login</button>
        </form>
        <a href="/UTMClubHub/register">Sign up</a>
      </div>
    </div>
  );
};

export default Login;
