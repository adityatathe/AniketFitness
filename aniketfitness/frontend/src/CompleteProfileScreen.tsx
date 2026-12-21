import { FormEvent, useState } from "react";
import BrandLogo from "./BrandLogo";
import "./auth.css";

async function postOnboarding(payload: {
  age: string;
  phone: string;
  gender: string;
  medicalConditions: string;
}) {
  const csrfRes = await fetch("/auth/csrf-token", { credentials: "same-origin" });
  const csrf = (await csrfRes.json()) as { token?: string };
  if (!csrfRes.ok || !csrf.token) {
    throw new Error("Session expired. Please sign in again.");
  }
  const res = await fetch("/api/client/onboarding", {
    method: "POST",
    credentials: "same-origin",
    headers: {
      "Content-Type": "application/json",
      "X-CSRF-TOKEN": csrf.token,
    },
    body: JSON.stringify(payload),
  });
  const json = (await res.json().catch(() => ({}))) as { message?: string; redirect?: string };
  if (!res.ok) {
    throw new Error(json.message || "Could not save your details.");
  }
  return json;
}

const MEDICAL_PRESETS = [
  "None",
  "Knee / Joint Pain",
  "Back / Spine Pain",
  "Asthma",
  "Hypertension (BP)",
  "Diabetes",
];

export default function CompleteProfileScreen({
  dark,
  onToggleDark,
  fullName,
  email,
  onCompleted,
}: {
  dark: boolean;
  onToggleDark: () => void;
  fullName: string;
  email: string;
  onCompleted: (redirect: string) => void;
}) {
  const [age, setAge] = useState("");
  const [phone, setPhone] = useState("");
  const [gender, setGender] = useState("Male");
  const [medicalConditions, setMedicalConditions] = useState("None");
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");

  const togglePreset = (preset: string) => {
    if (preset === "None") {
      setMedicalConditions("None");
      return;
    }
    const current = medicalConditions
      .split(",")
      .map((s) => s.trim())
      .filter((s) => s && s.toLowerCase() !== "none");
    if (current.includes(preset)) {
      const next = current.filter((s) => s !== preset);
      setMedicalConditions(next.length ? next.join(", ") : "None");
    } else {
      setMedicalConditions([...current, preset].join(", "));
    }
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (busy) return;
    setBusy(true);
    setMessage("");
    try {
      const res = await postOnboarding({ age, phone, gender, medicalConditions });
      onCompleted(res.redirect || "/client/dashboard");
    } catch (err) {
      setMessage(err instanceof Error ? err.message : "Could not save profile.");
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className={`app-shell auth-app ${dark ? "dark" : "light"}`}>
      <main className="screen auth-screen">
        <header className="page-header">
          <span className="onboarding-step-pill">Step 2 of 2</span>
          <BrandLogo />
          <button
            aria-label={dark ? "Switch to light mode" : "Switch to dark mode"}
            className="back-button"
            onClick={onToggleDark}
            type="button"
          >
            <svg aria-hidden="true" className="icon" viewBox="0 0 24 24">
              {dark ? (
                <>
                  <circle cx="12" cy="12" r="3.5" />
                  <path d="M12 2v2M12 20v2M4.93 4.93l1.42 1.42M17.65 17.65l1.42 1.42M2 12h2M20 12h2M4.93 19.07l1.42-1.42M17.65 6.35l1.42-1.42" />
                </>
              ) : (
                <path d="M20.2 15.1A8.5 8.5 0 0 1 8.9 3.8a8.5 8.5 0 1 0 11.3 11.3Z" />
              )}
            </svg>
          </button>
        </header>

        <div className="auth-card">
          <div className="onboarding-progress">
            <span />
          </div>

          <div className="auth-intro">
            <p className="eyebrow">Almost there</p>
            <h1>Complete Your Profile</h1>
            <p className="subtitle">
              Welcome{fullName ? `, ${fullName.split(" ")[0]}` : ""}! Share a few quick health &amp; contact details so your coach can safely customize your training.
            </p>
            {email && <span className="onboarding-email-pill">{email}</span>}
          </div>

          <form className="auth-form auth-form--signup" onSubmit={handleSubmit}>
            <div className="auth-grid-2">
              <label className="field">
                <span className="field__label">Age</span>
                <input
                  className="field__input"
                  inputMode="numeric"
                  min="10"
                  max="120"
                  name="age"
                  placeholder="24"
                  required
                  type="number"
                  value={age}
                  onChange={(e) => setAge(e.target.value)}
                />
              </label>

              <label className="field">
                <span className="field__label">Phone Number</span>
                <input
                  className="field__input"
                  inputMode="tel"
                  name="phone"
                  placeholder="9876543210"
                  required
                  type="tel"
                  value={phone}
                  onChange={(e) => setPhone(e.target.value)}
                />
              </label>
            </div>

            <fieldset className="gender">
              <legend className="field__label">Gender</legend>
              <div className="gender__options">
                {["Male", "Female", "Other"].map((option) => (
                  <button
                    aria-pressed={gender === option}
                    className={gender === option ? "is-selected" : ""}
                    key={option}
                    onClick={() => setGender(option)}
                    type="button"
                  >
                    <span>
                      {gender === option && (
                        <svg aria-hidden="true" className="icon" viewBox="0 0 24 24">
                          <path d="m5 12 4 4L19 6" />
                        </svg>
                      )}
                    </span>
                    {option}
                  </button>
                ))}
              </div>
            </fieldset>

            <div className="field">
              <span className="field__label">Medical Conditions / Injuries</span>
              <div className="medical-presets">
                {MEDICAL_PRESETS.map((preset) => {
                  const active =
                    preset === "None"
                      ? medicalConditions.trim().toLowerCase() === "none"
                      : medicalConditions.toLowerCase().includes(preset.toLowerCase());
                  return (
                    <button
                      key={preset}
                      type="button"
                      className={`medical-chip ${active ? "is-active" : ""}`}
                      onClick={() => togglePreset(preset)}
                    >
                      {preset}
                    </button>
                  );
                })}
              </div>
              <textarea
                className="field__textarea"
                rows={3}
                placeholder="Mention any injuries, allergies, surgery history, or write 'None'"
                value={medicalConditions}
                onChange={(e) => setMedicalConditions(e.target.value)}
              />
            </div>

            {message && (
              <p className="form-message" role="alert">
                {message}
              </p>
            )}

            <button className="button button--primary" disabled={busy} type="submit">
              <span>{busy ? "Saving profile…" : "Save & Enter Dashboard"}</span>
              <span className="button__icon">
                {busy ? (
                  <span className="btn-spinner" aria-hidden="true" />
                ) : (
                  <svg aria-hidden="true" className="icon" viewBox="0 0 24 24">
                    <path d="M5 12h14m-5-5 5 5-5 5" />
                  </svg>
                )}
              </span>
            </button>
          </form>
        </div>
      </main>
    </div>
  );
}
