import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { ApiError } from "../api/client";
import TextField from "../components/form/TextField";
import FormError from "../components/form/FormError";
import "../styles/auth-forms.css";

function validate({ name, email, password }) {
  const errors = {};
  if (!name.trim()) errors.name = "Name is required.";
  if (!email.trim()) errors.email = "University email is required.";
  if (!password) {
    errors.password = "Password is required.";
  } else if (password.length < 8 || password.length > 100) {
    errors.password = "Password must be between 8 and 100 characters.";
  }
  return errors;
}

export default function CreateAccountPage() {
  const { register, login } = useAuth();
  const navigate = useNavigate();

  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [userType, setUserType] = useState("STUDENT");
  const [fieldErrors, setFieldErrors] = useState({});
  const [formError, setFormError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();

    const nextFieldErrors = validate({ name, email, password });
    if (Object.keys(nextFieldErrors).length > 0) {
      setFieldErrors(nextFieldErrors);
      return;
    }

    setFieldErrors({});
    setFormError("");
    setSubmitting(true);
    try {
      await register({ name, email, password, userType });

      try {
        await login(email, password);
        navigate("/", { replace: true });
      } catch {
        navigate("/login", { replace: true, state: { justRegistered: true, email } });
      }
    } catch (err) {
      if (!(err instanceof ApiError)) {
        setFormError("Something went wrong. Please try again.");
      } else if (Object.keys(err.fieldErrors).length > 0) {
        setFieldErrors(err.fieldErrors);
      } else if (err.status === 409 || err.status === 400) {
        setFieldErrors({ email: err.message });
      } else {
        setFormError(err.message);
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="auth-card">
      <h2>Create an account</h2>
      <FormError message={formError} />
      <form onSubmit={handleSubmit} noValidate>
        <TextField
          label="Name"
          name="name"
          value={name}
          onChange={(e) => setName(e.target.value)}
          error={fieldErrors.name}
          placeholder="Your name"
        />
        <TextField
          label="University email"
          name="email"
          type="email"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          error={fieldErrors.email}
          placeholder="Your university email"
        />

        <div className="field">
          <span className="field__label">Account type</span>
          <div className="radio-group">
            <label>
              <input
                type="radio"
                name="userType"
                value="STUDENT"
                checked={userType === "STUDENT"}
                onChange={(e) => setUserType(e.target.value)}
              />
              Student
            </label>
            <label>
              <input
                type="radio"
                name="userType"
                value="FACULTY"
                checked={userType === "FACULTY"}
                onChange={(e) => setUserType(e.target.value)}
              />
              Faculty
            </label>
          </div>
        </div>

        <TextField
          label="Password"
          name="password"
          type="password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          error={fieldErrors.password}
          placeholder="Choose a password"
        />

        <button type="submit" className="btn-primary" disabled={submitting}>
          {submitting ? "Creating account..." : "Create account"}
        </button>
      </form>
      <p className="auth-card__footer">
        Already registered? <Link to="/login">Log in</Link>
      </p>
    </div>
  );
}
