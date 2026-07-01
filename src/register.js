import React, { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import "./register.css";

function CodeVerification({ stage, formData, loading, error, code, handleChange, handleSubmit, handleKeyDown, inputs}) {
  return (
      <div className="code-container">
            <h2 className="title">Enter Verification Code</h2>
            <div className="input-group">
              {code.map((digit, index) => (
                <input
                  key={index}
                  ref={(el) => (inputs[index] = el)}
                  type="text"
                  maxLength={1}
                  value={digit}
                  onChange={(e) => handleChange(index, e.target.value)}
                  onKeyDown={(e) => handleKeyDown(index, e)}
                  className="code-input"
                />
              ))}
            </div>
            {error && <p className="error-message">{error}</p>}
            <button onClick={handleSubmit} disabled={code.includes("") || loading} className="submit-button">
              {loading ? "Verifying..." : "Verify Code"}
            </button>
          </div>
    );
}

function MainRegister({ stage, formData, loading, error, handleChange, handleSubmit }) {
  useEffect(() => {
    // Set the blue gradient background for the Register page
    document.body.style.background = "linear-gradient(135deg, #007BFF, #1E90FF)";
    return () => {
      // Reset background when leaving the page
      document.body.style.background = "";
    };
  }, []);

  return (
    <div className="register-container">
      <h2>Register Form</h2>
      <form className="register-form" onSubmit={handleSubmit}>
        <div className="form-group-username">
          <label htmlFor="username">Username:</label>
          <input
            type="text"
            id="username"
            name="username"
            value={formData.username}
            onChange={handleChange}
            required
          />
        </div>
        <div className="form-group-password">
          <label htmlFor="password">Password:</label>
          <input
            type="password"
            id="password"
            name="password"
            value={formData.password}
            onChange={handleChange}
            required
          />
        </div>
        <div className="form-group-email">
          <label htmlFor="email">Email:</label>
          <input
            type="email"
            id="email"
            name="email"
            value={formData.email}
            onChange={handleChange}
            required
          />
        </div>
        <div className="form-group-secondaryname">
          <label htmlFor="secondaryName">Secondary Name:</label>
          <input
            type="text"
            id="secondaryName"
            name="secondaryName"
            value={formData.secondaryName}
            onChange={handleChange}
            required
          />
        </div>
        {error && <p className="error-message">{error}</p>}
        <button type="submit">Submit</button>
      </form>
    </div>
  );
}

function Farewell() {
  const navigate = useNavigate();

  const handleRedirect = () => {
    navigate("/UTMClubHub/login");
  };

  return (
    <div className="w-96 p-4 shadow-lg rounded-2xl border border-gray-200 text-center">
      <h2 className="text-xl font-semibold mb-4">One last test!</h2>
      <p className="mb-4">Click the button below to return to the login page.</p>
      <button
        onClick={handleRedirect}
        className="w-full p-2 bg-blue-500 text-white rounded"
      >
        Go To Login
      </button>
    </div>
  );
}

const Register = () => {
  const [formData, setFormData] = useState({
    username: "",
    password: "",
    email: "",
    secondaryName: ""
  });
  const [stage, setStage] = useState(0);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [code, setCode] = useState(new Array(6).fill(""));
  const inputs = Array(6).fill(null);

  const mainRegistrationHandleChange = (e) => {
    const { name, value } = e.target;
    setFormData({
      ...formData,
      [name]: value
    });
  };

  const mainRegistrationHandleSubmit = async (event) => {
    event.preventDefault();
    setError("");
    setLoading(true);
    try {
      const params = new URLSearchParams({ email: formData.email, username: formData.username,
        password : formData.password, secondary_name : formData.secondaryName}).toString();
      const url = `/UTMClubHub/VerifyRegistrationServlet?${params}`;
      const response = await fetch(url);
      const data = await response.json();
    if (!response.ok) {
      setError(data.message || "Registration failed");
      return;
    }
    setStage(1);
    } catch (err) {
      setError("Registration failed");
    } finally {
      setLoading(false);
    }
  };

  const codeVerificationHandleChange = (index, value) => {
      if (!/^[0-9]?$/.test(value)) return;
      const newCode = [...code];
      newCode[index] = value;
      setCode(newCode);

      if (value && index < 5) {
        inputs[index + 1]?.focus();
      }
    };

    const codeVerificationHandleKeyDown = (index, e) => {
      if (e.key === "Backspace" && !code[index] && index > 0) {
        inputs[index - 1]?.focus();
      }
    };

    const codeVerificationHandleSubmit = async () => {
       setLoading(true);
       setError("");
       try {
         const response = await fetch("/UTMClubHub/VerifyRegistrationServlet", {
           method: "POST",
           headers: { "Content-Type": "application/json" },
           body: JSON.stringify({ email: formData.email, code: code.join("") })
         });
         const data = await response.json();
         if (!response.ok) {
             setError(data.message || "Verification failed");
             return;
         }
         setStage(2);
       } catch (err) {
         setError("Failed to verify code");
       } finally {
         setLoading(false);
       }
     };

    if (stage == 0) return (<MainRegister formData={formData} stage={stage} loading={loading} error={error}
                             handleChange={mainRegistrationHandleChange} handleSubmit={mainRegistrationHandleSubmit}/>);
    else if (stage == 1) return (<CodeVerification formData={formData} stage={stage} loading={loading} error={error}
                                  code={code} inputs={inputs} handleKeyDown={codeVerificationHandleKeyDown}
                                  handleChange={codeVerificationHandleChange} handleSubmit={codeVerificationHandleSubmit}/>);
    else if (stage == 2) return (<Farewell />);
};

export default Register;
