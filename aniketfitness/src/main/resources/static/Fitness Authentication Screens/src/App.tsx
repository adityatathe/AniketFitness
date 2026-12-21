import { FormEvent, ReactNode, useRef, useState } from "react";
import heroImage from "./assets/fitness-hero.png";

type Screen = "index" | "login" | "signup" | "loginOtp" | "signupOtp" | "dashboard";
type IconName = "arrow" | "back" | "bolt" | "check" | "mail";

function Icon({ name }: { name: IconName }) {
  const paths: Record<IconName, ReactNode> = {
    arrow: <path d="M5 12h14m-5-5 5 5-5 5" />,
    back: <path d="m15 18-6-6 6-6" />,
    bolt: <path d="M13 2 4.5 13H11l-1 9 8.5-12H12l1-8Z" />,
    check: <path d="m5 12 4 4L19 6" />,
    mail: (
      <>
        <rect width="18" height="14" x="3" y="5" rx="2" />
        <path d="m3 7 9 6 9-6" />
      </>
    ),
  };

  return (
    <svg aria-hidden="true" className="icon" viewBox="0 0 24 24">
      {paths[name]}
    </svg>
  );
}

function Logo({ compact = false }: { compact?: boolean }) {
  return (
    <div className={`logo ${compact ? "logo--compact" : ""}`} aria-label="AniketFitness">
      <span className="logo__mark">
        <span className="logo__bar" />
        <span className="logo__a">A</span>
        <span className="logo__bar" />
      </span>
      <span className="logo__name">
        Aniket<span>Fitness</span>
      </span>
    </div>
  );
}

function PrimaryButton({
  children,
  onClick,
  type = "button",
}: {
  children: ReactNode;
  onClick?: () => void;
  type?: "button" | "submit";
}) {
  return (
    <button className="button button--primary" onClick={onClick} type={type}>
      <span>{children}</span>
      <span className="button__icon">
        <Icon name="arrow" />
      </span>
    </button>
  );
}

function SecondaryButton({ children, onClick }: { children: ReactNode; onClick: () => void }) {
  return (
    <button className="button button--secondary" onClick={onClick} type="button">
      {children}
    </button>
  );
}

function BackButton({ onClick }: { onClick: () => void }) {
  return (
    <button aria-label="Go back" className="back-button" onClick={onClick} type="button">
      <Icon name="back" />
    </button>
  );
}

function Field({
  label,
  name,
  placeholder,
  type = "text",
  required = true,
  inputMode,
}: {
  label: string;
  name: string;
  placeholder: string;
  type?: string;
  required?: boolean;
  inputMode?: "email" | "numeric" | "text";
}) {
  return (
    <label className="field">
      <span className="field__label">{label}</span>
      <input
        autoComplete={name}
        className="field__input"
        inputMode={inputMode}
        name={name}
        placeholder={placeholder}
        required={required}
        type={type}
      />
    </label>
  );
}

function AppHeader({ onBack }: { onBack: () => void }) {
  return (
    <header className="page-header">
      <BackButton onClick={onBack} />
      <Logo compact />
      <span className="page-header__spacer" />
    </header>
  );
}

function IndexScreen({ navigate }: { navigate: (screen: Screen) => void }) {
  return (
    <main className="screen index-screen">
      <div className="index-top">
        <Logo />
        <span className="index-tag">
          <Icon name="bolt" />
          Built for progress
        </span>
      </div>

      <div className="hero">
        <img alt="Athlete training with battle ropes" className="hero__image" src={heroImage} />
        <div className="hero__fade" />
        <div className="hero__metric hero__metric--top">
          <span>Weekly target</span>
          <strong>84%</strong>
          <i>
            <b />
          </i>
        </div>
        <div className="hero__metric hero__metric--bottom">
          <span className="hero__metric-icon">
            <Icon name="bolt" />
          </span>
          <span>
            <small>Today&apos;s streak</small>
            <strong>12 days</strong>
          </span>
        </div>
      </div>

      <section className="index-copy">
        <p className="eyebrow">Your strongest self awaits</p>
        <h1>Transform Your Fitness Journey</h1>
        <p className="subtitle">Train smarter. Track progress. Achieve more.</p>
      </section>

      <div className="index-actions">
        <PrimaryButton onClick={() => navigate("login")}>Login</PrimaryButton>
        <SecondaryButton onClick={() => navigate("signup")}>Create Account</SecondaryButton>
      </div>
      <p className="legal">By continuing, you agree to our Terms &amp; Privacy Policy.</p>
    </main>
  );
}

function AuthIntro({
  eyebrow,
  title,
  children,
}: {
  eyebrow: string;
  title: string;
  children: ReactNode;
}) {
  return (
    <div className="auth-intro">
      <p className="eyebrow">{eyebrow}</p>
      <h1>{title}</h1>
      <p className="subtitle">{children}</p>
    </div>
  );
}

function LoginScreen({ navigate }: { navigate: (screen: Screen) => void }) {
  const submit = (event: FormEvent) => {
    event.preventDefault();
    navigate("loginOtp");
  };

  return (
    <main className="screen auth-screen">
      <AppHeader onBack={() => navigate("index")} />
      <AuthIntro eyebrow="Member access" title="Welcome Back">
        Enter your email and we&apos;ll send a secure code to get you moving.
      </AuthIntro>
      <form className="auth-form" onSubmit={submit}>
        <Field inputMode="email" label="Email address" name="email" placeholder="you@example.com" type="email" />
        <PrimaryButton type="submit">Continue</PrimaryButton>
      </form>
      <div className="security-note">
        <span className="security-note__icon">
          <Icon name="check" />
        </span>
        <span>
          <strong>Password-free access</strong>
          We&apos;ll only use your email to securely sign you in.
        </span>
      </div>
      <p className="switch-copy">
        New to AniketFitness?
        <button onClick={() => navigate("signup")} type="button">
          Create an account
        </button>
      </p>
    </main>
  );
}

function SignupScreen({ navigate }: { navigate: (screen: Screen) => void }) {
  const [gender, setGender] = useState("Male");
  const submit = (event: FormEvent) => {
    event.preventDefault();
    navigate("signupOtp");
  };

  return (
    <main className="screen auth-screen auth-screen--signup">
      <AppHeader onBack={() => navigate("index")} />
      <AuthIntro eyebrow="Start your journey" title="Create Your Account">
        Tell us a little about you to personalize your fitness experience.
      </AuthIntro>
      <form className="auth-form auth-form--signup" onSubmit={submit}>
        <Field label="Full name" name="name" placeholder="Your full name" />
        <Field inputMode="email" label="Email address" name="email" placeholder="you@example.com" type="email" />
        <Field inputMode="numeric" label="Age" name="age" placeholder="Your age" type="number" />
        <fieldset className="gender">
          <legend>Gender</legend>
          <div className="gender__options">
            {["Male", "Female", "Other"].map((option) => (
              <button
                aria-pressed={gender === option}
                className={gender === option ? "is-selected" : ""}
                key={option}
                onClick={() => setGender(option)}
                type="button"
              >
                <span>{gender === option && <Icon name="check" />}</span>
                {option}
              </button>
            ))}
          </div>
        </fieldset>
        <PrimaryButton type="submit">Create Account</PrimaryButton>
      </form>
      <p className="switch-copy switch-copy--signup">
        Already have an account?
        <button onClick={() => navigate("login")} type="button">
          Login
        </button>
      </p>
    </main>
  );
}

function OtpScreen({
  mode,
  navigate,
}: {
  mode: "login" | "signup";
  navigate: (screen: Screen) => void;
}) {
  const [otp, setOtp] = useState(["", "", "", "", "", ""]);
  const [message, setMessage] = useState("");
  const inputs = useRef<Array<HTMLInputElement | null>>([]);

  const updateOtp = (value: string, index: number) => {
    const digit = value.replace(/\D/g, "").slice(-1);
    const next = [...otp];
    next[index] = digit;
    setOtp(next);
    setMessage("");
    if (digit && index < 5) inputs.current[index + 1]?.focus();
  };

  const verify = (event: FormEvent) => {
    event.preventDefault();
    if (otp.some((digit) => !digit)) {
      setMessage("Enter all 6 digits to continue.");
      return;
    }
    navigate("dashboard");
  };

  return (
    <main className="screen auth-screen otp-screen">
      <AppHeader onBack={() => navigate(mode === "login" ? "login" : "signup")} />
      <div className="otp-icon">
        <Icon name="mail" />
        <span>
          <Icon name="check" />
        </span>
      </div>
      <AuthIntro eyebrow="One last step" title="Check Your Email">
        We sent a 6-digit verification code to <strong>you@example.com</strong>
      </AuthIntro>
      <form className="auth-form" onSubmit={verify}>
        <div className="otp-field">
          <span className="field__label">Verification code</span>
          <div className="otp-inputs">
            {otp.map((digit, index) => (
              <input
                aria-label={`Digit ${index + 1}`}
                autoComplete={index === 0 ? "one-time-code" : "off"}
                inputMode="numeric"
                key={index}
                maxLength={1}
                onChange={(event) => updateOtp(event.target.value, index)}
                onKeyDown={(event) => {
                  if (event.key === "Backspace" && !digit && index > 0) inputs.current[index - 1]?.focus();
                }}
                ref={(element) => {
                  inputs.current[index] = element;
                }}
                value={digit}
              />
            ))}
          </div>
          {message && <span className="form-message">{message}</span>}
        </div>
        <PrimaryButton type="submit">Verify &amp; Continue</PrimaryButton>
      </form>
      <div className="resend">
        <p>Didn&apos;t receive a code?</p>
        <button onClick={() => setMessage("A new code has been sent.")} type="button">
          Resend OTP
        </button>
        {message.includes("sent") && <span>{message}</span>}
      </div>
      <p className="otp-help">Code expires in 09:42</p>
    </main>
  );
}

function DashboardScreen({ navigate }: { navigate: (screen: Screen) => void }) {
  return (
    <main className="screen dashboard-screen">
      <header className="dashboard-header">
        <Logo compact />
        <div className="avatar">AK</div>
      </header>
      <section className="dashboard-welcome">
        <p className="eyebrow">Monday, 24 June</p>
        <h1>Ready to move?</h1>
        <p className="subtitle">Your dashboard is waiting. Let&apos;s make today count.</p>
      </section>
      <div className="dashboard-card">
        <span className="dashboard-card__icon">
          <Icon name="check" />
        </span>
        <p>Authentication complete</p>
        <strong>Welcome to AniketFitness</strong>
      </div>
      <SecondaryButton onClick={() => navigate("index")}>Return to start</SecondaryButton>
    </main>
  );
}

export default function App() {
  const [screen, setScreen] = useState<Screen>("index");
  const navigate = (next: Screen) => {
    setScreen(next);
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  return (
    <div className="app-shell">
      {screen === "index" && <IndexScreen navigate={navigate} />}
      {screen === "login" && <LoginScreen navigate={navigate} />}
      {screen === "signup" && <SignupScreen navigate={navigate} />}
      {screen === "loginOtp" && <OtpScreen mode="login" navigate={navigate} />}
      {screen === "signupOtp" && <OtpScreen mode="signup" navigate={navigate} />}
      {screen === "dashboard" && <DashboardScreen navigate={navigate} />}
    </div>
  );
}
