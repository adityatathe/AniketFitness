import { useCallback, useEffect, useRef, useState, type FormEvent, type ReactNode } from "react";
import BrandLogo from "./BrandLogo";

type IconProps = {
  name: string;
  size?: number;
  strokeWidth?: number;
};

function Icon({ name, size = 20, strokeWidth = 1.8 }: IconProps) {
  const paths: Record<string, ReactNode> = {
    sun: (
      <>
        <circle cx="12" cy="12" r="3.5" />
        <path d="M12 2v2M12 20v2M4.93 4.93l1.42 1.42M17.65 17.65l1.42 1.42M2 12h2M20 12h2M4.93 19.07l1.42-1.42M17.65 6.35l1.42-1.42" />
      </>
    ),
    moon: <path d="M20.2 15.1A8.5 8.5 0 0 1 8.9 3.8a8.5 8.5 0 1 0 11.3 11.3Z" />,
    home: (
      <>
        <path d="m3 11 9-8 9 8" />
        <path d="M5 10v11h14V10M9 21v-7h6v7" />
      </>
    ),
    users: (
      <>
        <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" />
        <circle cx="9" cy="7" r="4" />
        <path d="M22 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75" />
      </>
    ),
    clipboard: (
      <>
        <rect x="4" y="4" width="16" height="17" rx="2.5" />
        <path d="M9 2h6v3H9zM8 10h8M8 14h8M8 18h5" />
      </>
    ),
    dumbbell: <path d="m6.5 6.5 11 11M3.5 8.5l5-5M15.5 20.5l5-5M2 11l9-9M13 22l9-9" />,
    play: (
      <>
        <rect x="3" y="4" width="18" height="16" rx="3" />
        <path d="m10 9 5 3-5 3Z" />
      </>
    ),
    user: (
      <>
        <circle cx="12" cy="8" r="4" />
        <path d="M4 21a8 8 0 0 1 16 0" />
      </>
    ),
    calendar: (
      <>
        <rect x="3" y="5" width="18" height="16" rx="3" />
        <path d="M16 3v4M8 3v4M3 10h18" />
      </>
    ),
    plus: <path d="M12 5v14M5 12h14" />,
    arrow: <path d="M5 12h14M14 7l5 5-5 5" />,
    check: <path d="m5 12 4 4L19 6" />,
    close: <path d="M18 6 6 18M6 6l12 12" />,
    share: (
      <>
        <circle cx="18" cy="5" r="3" />
        <circle cx="6" cy="12" r="3" />
        <circle cx="18" cy="19" r="3" />
        <path d="m8.59 13.51 6.83 3.98M15.41 6.51l-6.82 3.98" />
      </>
    ),
    smartphone: (
      <>
        <rect x="7" y="2" width="10" height="20" rx="2.5" />
        <path d="M11 18h2" />
      </>
    ),
    logout: <path d="M10 5H5a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h5M14 8l4 4-4 4M9 12h9" />,
    trash: <path d="M3 6h18M8 6V4h8v2M6 6l1 14h10l1-14" />,
    file: (
      <>
        <path d="M6 2h8l4 4v16H6Z" />
        <path d="M14 2v5h5M9 13h6M9 17h4" />
      </>
    ),
  };

  return (
    <svg
      aria-hidden="true"
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth={strokeWidth}
      strokeLinecap="round"
      strokeLinejoin="round"
    >
      {paths[name]}
    </svg>
  );
}

type ClientSummary = {
  id: string;
  fullName: string;
  email: string;
  phone: string;
  age: number | null;
  initials: string;
  memberCode: string;
  assigned: boolean;
  totalSessions: number;
  membershipActive: boolean;
  membershipPlan: string;
  membershipDaysLeft: number;
  latestReportNote?: string;
  latestReportDate?: string;
  reportCount?: number;
  photoCount?: number;
  medicalNotes?: string;
};

type ExerciseRow = {
  id: string;
  name: string;
  muscleGroup: string;
  equipment: string;
};

type PlanRow = {
  id: string;
  title: string;
  notes: string;
  clientName: string;
  exerciseCount: number;
};

type ScheduleRow = {
  scheduleId: string;
  clientId: string;
  clientName: string;
  planTitle: string;
  dateLabel: string;
  timeLabel: string;
  durationMin: number;
  status: string;
  clientNote: string;
  isToday: number | boolean;
};

type RecentSessionRow = {
  sessionId: string;
  clientName: string;
  title: string;
  dateLabel: string;
  totalSets: number;
  totalVolumeKg: number;
};

type VideoRow = {
  id: string;
  title: string;
  muscleGroup: string;
  youtubeVideoId: string;
};

type ClientDetail = {
  profile: {
    id: string;
    fullName: string;
    email: string;
    phone: string;
    age: number | null;
    memberCode: string;
    heightCm?: number | null;
    sex?: string | null;
    goals?: string | null;
    medicalNotes?: string | null;
  };
  membership: {
    active: boolean;
    planName: string;
    validUntil: string;
    daysLeft: number;
  };
  analytics: {
    totalSessions: number;
    totalVolumeKg: number;
    monthAttendanceDays: number;
    daysElapsedInMonth: number;
    attendancePct: number;
    currentWeightKg: number | null;
    weightDeltaKg: number | null;
    weightHistory: { id: string; weightKg: number; dateLabel: string }[];
  };
  measurements: {
    id: string;
    weightKg: number | null;
    chestCm: number | null;
    waistCm: number | null;
    armsCm: number | null;
    hipsCm: number | null;
    thighsCm: number | null;
    notes: string;
    dateLabel: string;
  }[];
  sessions: {
    sessionId: string;
    title: string;
    dateLabel: string;
    exerciseCount: number;
    totalSets: number;
    totalVolumeKg: number;
  }[];
  photos: {
    id: string;
    label: string;
    dateLabel: string;
    downloadUrl: string;
  }[];
  reports: {
    id: string;
    label: string;
    fileName: string;
    dateLabel: string;
    downloadUrl: string;
  }[];
};

type TrainerDashboardData = {
  user: {
    id: string;
    fullName: string;
    firstName: string;
    email: string;
    initials: string;
    avatarUrl: string | null;
    role: string;
    staffCode: string;
  };
  today: {
    dateLabel: string;
    greeting: string;
  };
  stats: {
    totalClients: number;
    assignedClients: number;
    activeMemberships: number;
    todaySessions: number;
    completedToday: number;
    totalPlans: number;
    totalExercises: number;
    totalVideos: number;
  };
  clients: ClientSummary[];
  exercises: ExerciseRow[];
  plans: PlanRow[];
  schedule: ScheduleRow[];
  recentSessions: RecentSessionRow[];
  videos: VideoRow[];
};

type TrainerModal = null | "schedule" | "plan" | "exercise" | "clientDetail" | "videoPlayer";

const navItems = [
  { label: "Overview", icon: "home" },
  { label: "Clients", icon: "users" },
  { label: "Plans", icon: "clipboard" },
  { label: "Exercises", icon: "dumbbell" },
  { label: "Videos", icon: "play" },
  { label: "Profile", icon: "user" },
];

function getTomorrowIsoDate(): string {
  const d = new Date();
  d.setDate(d.getDate() + 1);
  const yyyy = d.getFullYear();
  const mm = String(d.getMonth() + 1).padStart(2, "0");
  const dd = String(d.getDate()).padStart(2, "0");
  return `${yyyy}-${mm}-${dd}`;
}

async function getCsrfToken(): Promise<string> {
  const csrfRes = await fetch("/auth/csrf-token", { credentials: "same-origin" });
  const csrf = (await csrfRes.json()) as { token?: string };
  if (!csrfRes.ok || !csrf.token) throw new Error("Session expired. Please sign in again.");
  return csrf.token;
}

async function postJson(url: string, body?: unknown) {
  const token = await getCsrfToken();
  const res = await fetch(url, {
    method: "POST",
    credentials: "same-origin",
    headers: {
      "Content-Type": "application/json",
      "X-CSRF-TOKEN": token,
    },
    body: body !== undefined ? JSON.stringify(body) : "{}",
  });
  const data = (await res.json().catch(() => ({}))) as Record<string, unknown>;
  if (!res.ok) {
    throw new Error((data.message as string) || "Request failed.");
  }
  return data;
}

function resolveInitialTrainerTab(): string {
  const path = window.location.pathname;
  if (path === "/trainer/clients") return "Clients";
  if (path === "/trainer/workout-builder") return "Plans";
  if (path === "/trainer/exercise-library") return "Exercises";
  if (path === "/trainer/video-library" || path === "/admin/video-library") return "Videos";
  return "Overview";
}

export default function TrainerDashboard({
  dark,
  onToggleDark,
  onLogout,
  canInstall,
  onInstall,
}: {
  dark: boolean;
  onToggleDark: () => void;
  onLogout: () => void;
  canInstall: boolean;
  onInstall: () => Promise<boolean>;
}) {
  const [activeNav, setActiveNav] = useState(resolveInitialTrainerTab);
  const [data, setData] = useState<TrainerDashboardData | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [toast, setToast] = useState("");
  const [modal, setModal] = useState<TrainerModal>(null);
  const [lightboxPhoto, setLightboxPhoto] = useState<{ url: string; label: string; dateLabel?: string } | null>(null);
  const [clientSearch, setClientSearch] = useState("");

  const modalRef = useRef(modal);
  modalRef.current = modal;
  const lightboxRef = useRef(lightboxPhoto);
  lightboxRef.current = lightboxPhoto;

  const openLightbox = (photo: { url: string; label: string; dateLabel?: string }) => {
    setLightboxPhoto(photo);
    window.history.pushState({ aniketOverlay: "photo" }, "");
  };

  const closeLightbox = () => {
    if (window.history.state?.aniketOverlay === "photo") {
      window.history.back();
    } else {
      setLightboxPhoto(null);
    }
  };

  const closeModal = () => {
    if (window.history.state?.aniketOverlay === "modal") {
      window.history.back();
    } else {
      setModal(null);
    }
  };

  useEffect(() => {
    if (modal && window.history.state?.aniketOverlay !== "modal" && window.history.state?.aniketOverlay !== "photo") {
      window.history.pushState({ aniketOverlay: "modal" }, "");
    }
  }, [modal]);

  useEffect(() => {
    const onPopState = () => {
      if (lightboxRef.current) {
        setLightboxPhoto(null);
        return;
      }
      if (modalRef.current) {
        setModal(null);
      }
    };
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key !== "Escape") return;
      if (lightboxRef.current) {
        closeLightbox();
      } else if (modalRef.current) {
        closeModal();
      }
    };
    window.addEventListener("popstate", onPopState);
    window.addEventListener("keydown", onKeyDown);
    return () => {
      window.removeEventListener("popstate", onPopState);
      window.removeEventListener("keydown", onKeyDown);
    };
  }, []);

  // Client detail modal
  const [clientDetail, setClientDetail] = useState<ClientDetail | null>(null);
  const [loadingDetail, setLoadingDetail] = useState(false);

  // Schedule form (default date = tomorrow, no time field, duration & note optional)
  const [schedForm, setSchedForm] = useState({
    clientId: "",
    planId: "",
    date: getTomorrowIsoDate(),
    durationMin: "",
    trainerNote: "",
  });
  const [savingSched, setSavingSched] = useState(false);

  // Exercise form
  const [exForm, setExForm] = useState({ name: "", muscleGroup: "Chest", equipment: "" });
  const [savingEx, setSavingEx] = useState(false);

  // Plan builder form
  const [planForm, setPlanForm] = useState({ title: "", notes: "", clientId: "" });
  const [planExercises, setPlanExercises] = useState<
    { exerciseId: string; name: string; targetSets: string; targetReps: string; restSeconds: string; coachNotes: string }[]
  >([]);
  const [selectedExId, setSelectedExId] = useState("");
  const [savingPlan, setSavingPlan] = useState(false);

  // Video forms
  const [videoForm, setVideoForm] = useState({ title: "", muscleGroup: "", youtubeUrl: "" });
  const [savingVideo, setSavingVideo] = useState(false);
  const [shareTargetByVideo, setShareTargetByVideo] = useState<Record<string, string>>({});
  const [playingVideo, setPlayingVideo] = useState<{ title: string; youtubeId: string } | null>(null);

  const announce = useCallback((message: string) => {
    setToast(message);
    window.setTimeout(() => setToast(""), 2800);
  }, []);

  const fetchDashboard = useCallback(async () => {
    try {
      const res = await fetch("/api/trainer/dashboard", { credentials: "same-origin" });
      if (res.status === 401) {
        onLogout();
        return;
      }
      if (!res.ok) {
        throw new Error("Could not load trainer dashboard.");
      }
      const json = (await res.json()) as TrainerDashboardData;
      setData(json);
      setSchedForm((prev) => ({
        ...prev,
        clientId: prev.clientId || json.clients[0]?.id || "",
        planId: prev.planId && json.plans.some((p) => p.id === prev.planId) ? prev.planId : json.plans[0]?.id || "",
      }));
      setSelectedExId((prev) =>
        prev && json.exercises.some((ex) => ex.id === prev) ? prev : json.exercises[0]?.id || ""
      );
      setError("");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Network error loading trainer dashboard.");
    } finally {
      setLoading(false);
    }
  }, [onLogout]);

  useEffect(() => {
    fetchDashboard();
  }, [fetchDashboard]);

  const openScheduleModal = (presetClientId?: string, presetPlanId?: string) => {
    setSchedForm((prev) => ({
      ...prev,
      clientId: presetClientId || prev.clientId || data?.clients[0]?.id || "",
      planId: presetPlanId || prev.planId || data?.plans[0]?.id || "",
      date: getTomorrowIsoDate(),
    }));
    setModal("schedule");
  };

  const handleOpenClientDetail = async (clientId: string) => {
    setModal("clientDetail");
    setLoadingDetail(true);
    setClientDetail(null);
    try {
      const res = await fetch(`/api/trainer/clients/${clientId}`, { credentials: "same-origin" });
      if (!res.ok) throw new Error("Could not load client details.");
      const json = (await res.json()) as ClientDetail;
      setClientDetail(json);
    } catch (err) {
      announce(err instanceof Error ? err.message : "Error loading client.");
      setModal(null);
    } finally {
      setLoadingDetail(false);
    }
  };

  const handleAssignClient = async (clientId: string) => {
    try {
      const res = await postJson(`/api/trainer/clients/${clientId}/assign`);
      announce((res.message as string) || "Client assigned");
      await fetchDashboard();
    } catch (err) {
      announce(err instanceof Error ? err.message : "Could not assign client.");
    }
  };

  const handleToggleMembership = async (clientId: string, activate: boolean) => {
    try {
      const res = await postJson(`/api/trainer/clients/${clientId}/membership`, {
        action: activate ? "ACTIVATE" : "DEACTIVATE",
        days: 30,
        planName: "Monthly Membership",
      });
      announce((res.message as string) || "Membership updated");
      await fetchDashboard();
      if (modal === "clientDetail" && clientDetail?.profile.id === clientId) {
        await handleOpenClientDetail(clientId);
      }
    } catch (err) {
      announce(err instanceof Error ? err.message : "Could not update membership.");
    }
  };

  const handleCreateExercise = async (e: FormEvent) => {
    e.preventDefault();
    if (savingEx) return;
    setSavingEx(true);
    try {
      const res = await postJson("/api/trainer/exercises", exForm);
      announce((res.message as string) || "Exercise added");
      setExForm({ name: "", muscleGroup: exForm.muscleGroup, equipment: "" });
      setModal(null);
      await fetchDashboard();
    } catch (err) {
      announce(err instanceof Error ? err.message : "Could not add exercise.");
    } finally {
      setSavingEx(false);
    }
  };

  const handleDeleteExercise = async (exerciseId: string) => {
    try {
      const res = await postJson(`/api/trainer/exercises/${exerciseId}/delete`);
      announce((res.message as string) || "Exercise deleted");
      await fetchDashboard();
    } catch (err) {
      announce(err instanceof Error ? err.message : "Could not delete exercise.");
    }
  };

  const handleAddExerciseToPlan = () => {
    if (!data || !selectedExId) return;
    const found = data.exercises.find((ex) => ex.id === selectedExId);
    if (!found) return;
    setPlanExercises((prev) => [
      ...prev,
      {
        exerciseId: found.id,
        name: found.name,
        targetSets: "3",
        targetReps: "8-12",
        restSeconds: "90",
        coachNotes: "",
      },
    ]);
  };

  const handleCreatePlan = async (e: FormEvent) => {
    e.preventDefault();
    if (savingPlan) return;
    setSavingPlan(true);
    try {
      const payload = {
        title: planForm.title,
        notes: planForm.notes,
        clientId: planForm.clientId || null,
        exercises: planExercises.map((ex) => ({
          exerciseId: ex.exerciseId,
          targetSets: parseInt(ex.targetSets, 10) || 3,
          targetReps: ex.targetReps || "8-12",
          restSeconds: parseInt(ex.restSeconds, 10) || 90,
          coachNotes: ex.coachNotes,
        })),
      };
      const res = await postJson("/api/trainer/plans", payload);
      announce((res.message as string) || "Plan created");
      setPlanForm({ title: "", notes: "", clientId: "" });
      setPlanExercises([]);
      setModal(null);
      await fetchDashboard();
    } catch (err) {
      announce(err instanceof Error ? err.message : "Could not create plan.");
    } finally {
      setSavingPlan(false);
    }
  };

  const handleDeletePlan = async (planId: string) => {
    try {
      const res = await postJson(`/api/trainer/plans/${planId}/delete`);
      announce((res.message as string) || "Plan deleted");
      await fetchDashboard();
    } catch (err) {
      announce(err instanceof Error ? err.message : "Could not delete plan.");
    }
  };

  const handleScheduleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (savingSched) return;
    setSavingSched(true);
    try {
      const res = await postJson("/api/trainer/schedule", schedForm);
      announce((res.message as string) || "Workout scheduled");
      setSchedForm((prev) => ({ ...prev, durationMin: "", trainerNote: "" }));
      setModal(null);
      await fetchDashboard();
    } catch (err) {
      announce(err instanceof Error ? err.message : "Could not schedule workout.");
    } finally {
      setSavingSched(false);
    }
  };

  const handleMarkAttendance = async (scheduleId: string, status: "PRESENT" | "ABSENT" | "CANCELLED") => {
    try {
      const res = await postJson(`/api/trainer/schedule/${scheduleId}/attendance`, { status });
      announce((res.message as string) || "Attendance updated");
      await fetchDashboard();
    } catch (err) {
      announce(err instanceof Error ? err.message : "Could not update attendance.");
    }
  };

  const handleAddVideo = async (e: FormEvent) => {
    e.preventDefault();
    if (savingVideo) return;
    setSavingVideo(true);
    try {
      const res = await postJson("/api/trainer/videos", videoForm);
      announce((res.message as string) || "Video added");
      setVideoForm({ title: "", muscleGroup: "", youtubeUrl: "" });
      await fetchDashboard();
    } catch (err) {
      announce(err instanceof Error ? err.message : "Could not add video.");
    } finally {
      setSavingVideo(false);
    }
  };

  const handleDeleteVideo = async (videoId: string) => {
    try {
      const res = await postJson(`/api/trainer/videos/${videoId}/delete`);
      announce((res.message as string) || "Video deleted");
      await fetchDashboard();
    } catch (err) {
      announce(err instanceof Error ? err.message : "Could not delete video.");
    }
  };

  const handleShareVideo = async (videoId: string) => {
    const clientId = shareTargetByVideo[videoId] || data?.clients[0]?.id;
    if (!clientId) {
      announce("No client selected to share with.");
      return;
    }
    try {
      const res = await postJson(`/api/trainer/videos/${videoId}/share`, { clientId });
      announce((res.message as string) || "Video shared for 24h");
    } catch (err) {
      announce(err instanceof Error ? err.message : "Could not share video.");
    }
  };

  const handleLogout = async () => {
    try {
      await postJson("/api/client/logout");
    } catch {
      // Proceed to client-side logout
    }
    onLogout();
  };

  if (loading) {
    return (
      <div className={dark ? "app dark" : "app light"}>
        <main className="phone-shell dashboard-loading">
          <div className="loading-spinner" />
          <p>Loading trainer console...</p>
        </main>
      </div>
    );
  }

  if (error || !data) {
    return (
      <div className={dark ? "app dark" : "app light"}>
        <main className="phone-shell dashboard-loading">
          <p>{error || "Unable to load trainer dashboard."}</p>
          <button className="screen-primary" onClick={fetchDashboard}>
            <span>Retry</span>
            <Icon name="arrow" size={16} />
          </button>
        </main>
      </div>
    );
  }

  const { user, today, stats, clients, exercises, plans, schedule, recentSessions, videos } = data;
  const todayPct = stats.todaySessions > 0 ? Math.round((stats.completedToday * 100) / stats.todaySessions) : 0;
  const compactRingCirc = 169.65;
  const compactRingOffset = compactRingCirc * (1 - Math.min(100, Math.max(0, todayPct)) / 100);
  const filteredClients = clients.filter(
    (c) =>
      c.fullName.toLowerCase().includes(clientSearch.toLowerCase()) ||
      c.email.toLowerCase().includes(clientSearch.toLowerCase())
  );

  return (
    <div className={dark ? "app dark" : "app light"}>
      <main className="phone-shell">
        <header className="topbar">
          <BrandLogo />
          <div className="header-actions">
            <span className="pill">{user.role}</span>
            <button
              className="icon-button"
              onClick={onToggleDark}
              aria-label={dark ? "Switch to light mode" : "Switch to dark mode"}
            >
              <Icon name={dark ? "sun" : "moon"} size={18} />
            </button>
            <button
              className="avatar profile-avatar"
              aria-label="Open trainer profile"
              onClick={() => setActiveNav("Profile")}
            >
              {user.avatarUrl ? <img src={user.avatarUrl} alt={user.firstName} /> : user.initials}
            </button>
          </div>
        </header>

        {activeNav === "Overview" && (
          <>
            <section className="greeting">
              <div>
                <p>{today.dateLabel}</p>
                <h1>
                  {today.greeting}, <strong>{user.firstName}</strong>
                </h1>
              </div>
              <div className="readiness is-active">
                <span />
                Coach Console
              </div>
            </section>

            <section className="workout-card">
              <div className="workout-glow" />
              <div className="workout-topline">
                <div className="active-badge">
                  <span /> Today’s coaching load
                </div>
                <span className="exercise-count">
                  <b>{stats.completedToday}</b> / {stats.todaySessions} completed
                </span>
              </div>
              <div className="workout-body">
                <div className="workout-copy">
                  <span className="eyebrow">Trainer command</span>
                  <h2>{stats.assignedClients} Active Clients</h2>
                  <p>
                    {stats.todaySessions > 0
                      ? `${stats.todaySessions} session${stats.todaySessions > 1 ? "s" : ""} scheduled today · ${stats.activeMemberships} active plans`
                      : "Schedule a workout plan for tomorrow or manage exercises & clients"}
                  </p>
                  <div className="workout-meta">
                    <span>{stats.totalPlans} plans</span>
                    <i />
                    <span>{stats.totalExercises} exercises</span>
                    <i />
                    <span>{stats.totalVideos} videos</span>
                  </div>
                </div>
                <div className="activity-ring compact-ring" aria-label={`${todayPct} percent sessions completed`}>
                  <svg viewBox="0 0 64 64" aria-hidden="true">
                    <circle className="compact-ring-track" cx="32" cy="32" r="27" />
                    <circle
                      className="compact-ring-value"
                      cx="32"
                      cy="32"
                      r="27"
                      style={{ strokeDasharray: compactRingCirc, strokeDashoffset: compactRingOffset }}
                    />
                  </svg>
                  <div>
                    <span>{todayPct}%</span>
                    <small>today</small>
                  </div>
                </div>
              </div>
              <button className="start-button" onClick={() => openScheduleModal()}>
                <span>
                  <Icon name="calendar" size={18} /> Schedule client workout
                </span>
                <Icon name="arrow" size={18} />
              </button>
            </section>

            <section className="quick-section">
              <div className="section-heading compact">
                <div>
                  <span className="section-kicker">Coaching tools</span>
                  <h2>Quick Actions</h2>
                </div>
              </div>
              <div className="quick-grid">
                <button onClick={() => setActiveNav("Clients")}>
                  <span>
                    <Icon name="users" size={22} />
                  </span>
                  <small>Clients</small>
                </button>
                <button onClick={() => setActiveNav("Plans")}>
                  <span>
                    <Icon name="clipboard" size={22} />
                  </span>
                  <small>Plans</small>
                </button>
                <button onClick={() => setActiveNav("Exercises")}>
                  <span>
                    <Icon name="dumbbell" size={22} />
                  </span>
                  <small>Exercises</small>
                </button>
                <button onClick={() => setActiveNav("Videos")}>
                  <span>
                    <Icon name="play" size={22} />
                  </span>
                  <small>Videos</small>
                </button>
              </div>
            </section>

            <section className="progress-section">
              <div className="section-heading">
                <div>
                  <span className="section-kicker">Attendance &amp; schedule</span>
                  <h2>Scheduled Sessions</h2>
                </div>
                <button onClick={() => openScheduleModal()}>
                  Schedule <Icon name="plus" size={15} />
                </button>
              </div>
              {schedule.length === 0 ? (
                <div className="empty-card">
                  <Icon name="calendar" size={28} />
                  <h3>No upcoming sessions</h3>
                  <p>Tap Schedule client workout above to assign a workout plan for tomorrow.</p>
                </div>
              ) : (
                <div className="modal-list">
                  {schedule.slice(0, 8).map((s) => (
                    <div key={s.scheduleId} className="trainer-list-card">
                      <div className="modal-row-top">
                        <div>
                          <strong>{s.clientName}</strong>
                          <small>
                            {s.planTitle} · {s.dateLabel} · {s.durationMin} min
                          </small>
                        </div>
                        <span className="pill">{s.status}</span>
                      </div>
                      <div className="modal-actions">
                        <button onClick={() => handleMarkAttendance(s.scheduleId, "PRESENT")}>Present</button>
                        <button onClick={() => handleMarkAttendance(s.scheduleId, "ABSENT")}>Absent</button>
                        <button onClick={() => handleMarkAttendance(s.scheduleId, "CANCELLED")}>Cancel</button>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </section>

            {recentSessions.length > 0 && (
              <section className="progress-section">
                <div className="section-heading">
                  <div>
                    <span className="section-kicker">Client logs</span>
                    <h2>Recent Workouts</h2>
                  </div>
                </div>
                <div className="modal-list">
                  {recentSessions.slice(0, 5).map((rs) => (
                    <div key={rs.sessionId} className="trainer-list-card">
                      <div className="modal-row-top">
                        <div>
                          <strong>{rs.clientName}</strong>
                          <small>
                            {rs.title} · {rs.dateLabel}
                          </small>
                        </div>
                        <span className="pill">{Number(rs.totalVolumeKg).toLocaleString()} kg</span>
                      </div>
                    </div>
                  ))}
                </div>
              </section>
            )}
          </>
        )}

        {activeNav === "Clients" && (
          <section className="app-screen">
            <div className="screen-title">
              <span className="section-kicker">Roster &amp; analytics</span>
              <div>
                <h1>Clients</h1>
                <span>{stats.totalClients} total</span>
              </div>
              <p>Tap any client to view full analytics, measurements with dates &amp; photos</p>
            </div>

            <div className="trainer-search-box">
              <input
                type="text"
                placeholder="Search client by name or email..."
                value={clientSearch}
                onChange={(e) => setClientSearch(e.target.value)}
              />
            </div>

            {filteredClients.length === 0 ? (
              <div className="empty-card">
                <Icon name="users" size={30} />
                <h3>No matching clients</h3>
                <p>Clients who sign up with AniketFitness will appear here automatically.</p>
              </div>
            ) : (
              <div className="modal-list">
                {filteredClients.map((c) => (
                  <div
                    key={c.id}
                    role="button"
                    tabIndex={0}
                    className="trainer-list-card trainer-list-card--clickable"
                    onClick={() => handleOpenClientDetail(c.id)}
                    onKeyDown={(e) => {
                      if (e.key === "Enter" || e.key === " ") {
                        e.preventDefault();
                        handleOpenClientDetail(c.id);
                      }
                    }}
                  >
                    <div className="trainer-client-head">
                      <div className="avatar coach-avatar">{c.initials}</div>
                      <div className="trainer-client-copy">
                        <strong>{c.fullName}</strong>
                        <small>
                          {c.email} · {c.memberCode}
                        </small>
                        <small>
                          {c.totalSessions} workouts · {c.photoCount ?? 0} photos ·{" "}
                          {c.membershipActive ? `${c.membershipPlan} (${c.membershipDaysLeft}d left)` : "No active plan"}
                        </small>
                      </div>
                      <span className={`pill ${c.membershipActive ? "pill-active" : ""}`}>
                        {c.membershipActive ? "Active" : "Inactive"}
                      </span>
                    </div>

                    {c.medicalNotes && c.medicalNotes.trim().toLowerCase() !== "none" && (
                      <div className="client-report-note">
                        <Icon name="clipboard" size={14} />
                        <span>
                          <strong>Medical:</strong> {c.medicalNotes}
                        </span>
                      </div>
                    )}

                    {c.latestReportNote && (
                      <div className="client-report-note">
                        <Icon name="file" size={14} />
                        <span>
                          <strong>Health Report:</strong> {c.latestReportNote}
                          {c.latestReportDate ? ` · ${c.latestReportDate}` : ""}
                        </span>
                      </div>
                    )}

                    <div className="trainer-card-actions" onClick={(e) => e.stopPropagation()}>
                      <button className="trainer-btn-primary" onClick={() => openScheduleModal(c.id)}>
                        Schedule Workout
                      </button>
                      {!c.assigned && (
                        <button className="trainer-btn-secondary" onClick={() => handleAssignClient(c.id)}>
                          Assign to Me
                        </button>
                      )}
                      <button
                        className="trainer-btn-secondary"
                        onClick={() => handleToggleMembership(c.id, !c.membershipActive)}
                      >
                        {c.membershipActive ? "Deactivate" : "Activate 30d"}
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </section>
        )}

        {activeNav === "Plans" && (
          <section className="app-screen">
            <div className="screen-title">
              <span className="section-kicker">Workout programming</span>
              <div>
                <h1>Workout Plans</h1>
                <span>{plans.length} total plans</span>
              </div>
              <p>Create custom multi-exercise plans or schedule directly for clients</p>
            </div>

            <div className="modal-stack">
              <button className="screen-primary" onClick={() => setModal("plan")}>
                <span>
                  <Icon name="plus" size={18} /> Build New Workout Plan
                </span>
                <Icon name="arrow" size={18} />
              </button>

              {plans.length === 0 ? (
                <div className="empty-card">
                  <Icon name="clipboard" size={28} />
                  <h3>No workout plans yet</h3>
                  <p>Add an exercise or build a workout plan above — it will appear here immediately.</p>
                </div>
              ) : (
                <div className="modal-list">
                  {plans.map((p) => (
                    <div key={p.id} className="trainer-list-card">
                      <div className="modal-row-top">
                        <div>
                          <strong>{p.title}</strong>
                          <small>
                            {p.exerciseCount} exercise{p.exerciseCount === 1 ? "" : "s"} · {p.clientName}
                          </small>
                          {p.notes && <small>{p.notes}</small>}
                        </div>
                        <div className="modal-row-actions">
                          <button className="pill-link" onClick={() => openScheduleModal(undefined, p.id)}>
                            Schedule
                          </button>
                          <button
                            className="icon-del"
                            onClick={() => handleDeletePlan(p.id)}
                            aria-label={`Delete plan ${p.title}`}
                            title="Delete plan"
                          >
                            <Icon name="trash" size={14} />
                          </button>
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </section>
        )}

        {activeNav === "Exercises" && (
          <section className="app-screen">
            <div className="screen-title">
              <span className="section-kicker">Exercise catalog</span>
              <div>
                <h1>Exercises</h1>
                <span>{exercises.length} total added</span>
              </div>
              <p>Every added exercise is also added to Workout Plans for quick scheduling</p>
            </div>

            <div className="modal-stack">
              <button className="screen-primary" onClick={() => setModal("exercise")}>
                <span>
                  <Icon name="plus" size={18} /> Add New Exercise
                </span>
                <Icon name="arrow" size={18} />
              </button>

              {exercises.length === 0 ? (
                <div className="empty-card">
                  <Icon name="dumbbell" size={28} />
                  <h3>No exercises added yet</h3>
                  <p>Add exercises like Bench Press, Squats, or Deadlift — they will sync to Plans too.</p>
                </div>
              ) : (
                <div className="modal-list">
                  {exercises.map((ex) => (
                    <div key={ex.id} className="trainer-list-card modal-row-top">
                      <div>
                        <strong>{ex.name}</strong>
                        <small>
                          {ex.muscleGroup}
                          {ex.equipment ? ` · ${ex.equipment}` : ""}
                        </small>
                      </div>
                      <div className="modal-row-actions">
                        <span className="pill">{ex.muscleGroup}</span>
                        <button
                          className="icon-del"
                          onClick={() => handleDeleteExercise(ex.id)}
                          aria-label={`Delete exercise ${ex.name}`}
                          title="Delete exercise"
                        >
                          <Icon name="trash" size={14} />
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </section>
        )}

        {activeNav === "Videos" && (
          <section className="app-screen">
            <div className="screen-title">
              <span className="section-kicker">Coaching library</span>
              <div>
                <h1>Video Library</h1>
                <span>{videos.length} videos</span>
              </div>
              <p>Add YouTube form guides, delete mistakes &amp; share 24-hour restricted links</p>
            </div>

            <form className="modal-form" onSubmit={handleAddVideo}>
              <h4>Add YouTube Training Video</h4>
              <input
                type="text"
                required
                placeholder="Video title (e.g. Competition Prep Guide)"
                value={videoForm.title}
                onChange={(e) => setVideoForm({ ...videoForm, title: e.target.value })}
              />
              <div className="meas-grid">
                <input
                  type="text"
                  placeholder="Muscle group / tag"
                  value={videoForm.muscleGroup}
                  onChange={(e) => setVideoForm({ ...videoForm, muscleGroup: e.target.value })}
                />
                <input
                  type="url"
                  required
                  placeholder="https://youtube.com/watch?v=..."
                  value={videoForm.youtubeUrl}
                  onChange={(e) => setVideoForm({ ...videoForm, youtubeUrl: e.target.value })}
                />
              </div>
              <button className="modal-submit" type="submit" disabled={savingVideo}>
                {savingVideo ? "Adding..." : "Add Video to Library"}
              </button>
            </form>

            <div className="video-list-heading">
              <h2>Your Videos</h2>
              <span>24h client sharing</span>
            </div>

            {videos.length === 0 ? (
              <div className="empty-card">
                <Icon name="play" size={28} />
                <h3>No videos added yet</h3>
                <p>Add a YouTube coaching video above, then share it with any client.</p>
              </div>
            ) : (
              <div className="modal-list">
                {videos.map((v) => (
                  <div key={v.id} className="trainer-list-card">
                    <div className="modal-row-top">
                      <div>
                        <strong>{v.title}</strong>
                        <small>{v.muscleGroup}</small>
                      </div>
                      <div className="modal-row-actions">
                        <button
                          className="pill-link"
                          onClick={() => {
                            setPlayingVideo({ title: v.title, youtubeId: v.youtubeVideoId });
                            setModal("videoPlayer");
                          }}
                        >
                          Preview
                        </button>
                        <button
                          className="icon-del"
                          onClick={() => handleDeleteVideo(v.id)}
                          aria-label={`Delete video ${v.title}`}
                          title="Delete video"
                        >
                          <Icon name="trash" size={14} />
                        </button>
                      </div>
                    </div>
                    {clients.length > 0 && (
                      <div className="trainer-share-row">
                        <select
                          value={shareTargetByVideo[v.id] || clients[0].id}
                          onChange={(e) =>
                            setShareTargetByVideo((prev) => ({ ...prev, [v.id]: e.target.value }))
                          }
                        >
                          {clients.map((c) => (
                            <option key={c.id} value={c.id}>
                              {c.fullName}
                            </option>
                          ))}
                        </select>
                        <button className="trainer-btn-primary" onClick={() => handleShareVideo(v.id)}>
                          <Icon name="share" size={14} /> Share 24h
                        </button>
                      </div>
                    )}
                  </div>
                ))}
              </div>
            )}
          </section>
        )}

        {activeNav === "Profile" && (
          <section className="app-screen profile-screen">
            <div className="screen-title">
              <span className="section-kicker">Staff account</span>
              <div>
                <h1>Profile</h1>
                <span>{user.staffCode}</span>
              </div>
            </div>
            <div className="profile-hero">
              <div className="profile-large">
                {user.avatarUrl ? <img src={user.avatarUrl} alt={user.fullName} /> : user.initials}
              </div>
              <div>
                <h2>{user.fullName}</h2>
                <p>{user.email}</p>
                <span>
                  {user.role} · {user.staffCode}
                </span>
              </div>
            </div>

            <div className="settings-card">
              <button
                className="setting-row"
                onClick={async () => {
                  if (canInstall) {
                    await onInstall();
                  } else {
                    announce("Tap browser ⋮ menu → Install app");
                  }
                }}
              >
                <span className="feature-icon">
                  <Icon name="smartphone" size={20} />
                </span>
                <div>
                  <strong>Install App</strong>
                  <small>{canInstall ? "Install directly on home screen" : "Use browser ⋮ menu → Install app"}</small>
                </div>
                <Icon name="arrow" size={17} />
              </button>
              <div className="setting-row">
                <span className="feature-icon">
                  <Icon name={dark ? "moon" : "sun"} size={20} />
                </span>
                <div>
                  <strong>{dark ? "Dark mode" : "Light mode"}</strong>
                  <small>{dark ? "Switch to bright Light Mode" : "Switch to low-glare Dark Mode"}</small>
                </div>
                <button
                  className={`theme-switch ${dark ? "on" : ""}`}
                  onClick={onToggleDark}
                  aria-label="Toggle dark mode"
                >
                  <span />
                </button>
              </div>
              <button className="setting-row logout-row" onClick={handleLogout}>
                <span className="feature-icon">
                  <Icon name="logout" size={20} />
                </span>
                <div>
                  <strong>Log out</strong>
                  <small>Securely end your trainer session</small>
                </div>
                <Icon name="arrow" size={17} />
              </button>
            </div>
            <p className="app-version">AniketFitness Trainer Console · Connected Live</p>
          </section>
        )}

        <nav className="bottom-nav bottom-nav--six" aria-label="Trainer navigation">
          {navItems.map((item) => {
            const active = activeNav === item.label;
            return (
              <button
                key={item.label}
                className={active ? "active" : ""}
                onClick={() => {
                  setActiveNav(item.label);
                  window.scrollTo({ top: 0, behavior: "smooth" });
                }}
                aria-current={active ? "page" : undefined}
              >
                <span>
                  <Icon name={item.icon} size={19} />
                </span>
                <small>{item.label}</small>
              </button>
            );
          })}
        </nav>

        {modal && (
          <div className="modal-backdrop" onClick={closeModal} role="dialog" aria-modal="true">
            <div className="modal-sheet" onClick={(e) => e.stopPropagation()}>
              <div className="modal-header">
                <h3>
                  {modal === "schedule" && "Schedule Client Workout"}
                  {modal === "plan" && "Build Workout Plan"}
                  {modal === "exercise" && "Add Exercise"}
                  {modal === "clientDetail" && (clientDetail?.profile.fullName || "Client Analytics & Info")}
                  {modal === "videoPlayer" && (playingVideo?.title || "Video Preview")}
                </h3>
                <button className="icon-button" onClick={closeModal} aria-label="Close">
                  <Icon name="close" size={18} />
                </button>
              </div>

              <div className="modal-body">
                {modal === "schedule" && (
                  <form className="modal-form schedule-unified-form" onSubmit={handleScheduleSubmit}>
                    <div className="picker-section">
                      <span className="picker-label">Select Client</span>
                      {clients.length === 0 ? (
                        <p className="muted-note">No clients registered yet.</p>
                      ) : (
                        <div className="picker-list">
                          {clients.map((c) => {
                            const selected = schedForm.clientId === c.id;
                            return (
                              <button
                                key={c.id}
                                type="button"
                                className={`picker-card ${selected ? "is-selected" : ""}`}
                                onClick={() => setSchedForm({ ...schedForm, clientId: c.id })}
                              >
                                <span className="picker-avatar">{c.initials}</span>
                                <span className="picker-copy">
                                  <strong>{c.fullName}</strong>
                                  <small>{c.email}</small>
                                </span>
                                <span className="picker-check">
                                  <Icon name="check" size={14} />
                                </span>
                              </button>
                            );
                          })}
                        </div>
                      )}
                    </div>

                    <div className="picker-section">
                      <div className="modal-row-top">
                        <span className="picker-label">Select Workout Plan</span>
                        <button
                          type="button"
                          className="pill-link"
                          onClick={() => setModal("plan")}
                        >
                          + New Plan
                        </button>
                      </div>
                      {plans.length === 0 ? (
                        <div className="picker-empty">
                          <p className="muted-note">No workout plans yet. Add an exercise or create a plan first.</p>
                          <button
                            type="button"
                            className="trainer-btn-primary"
                            onClick={() => setModal("exercise")}
                          >
                            + Add Exercise
                          </button>
                        </div>
                      ) : (
                        <div className="picker-list">
                          {plans.map((p) => {
                            const selected = schedForm.planId === p.id;
                            return (
                              <button
                                key={p.id}
                                type="button"
                                className={`picker-card ${selected ? "is-selected" : ""}`}
                                onClick={() => setSchedForm({ ...schedForm, planId: p.id })}
                              >
                                <span className="picker-avatar">
                                  <Icon name="dumbbell" size={16} />
                                </span>
                                <span className="picker-copy">
                                  <strong>{p.title}</strong>
                                  <small>
                                    {p.exerciseCount} exercise{p.exerciseCount === 1 ? "" : "s"}
                                    {p.notes ? ` · ${p.notes}` : ""}
                                  </small>
                                </span>
                                <span className="picker-check">
                                  <Icon name="check" size={14} />
                                </span>
                              </button>
                            );
                          })}
                        </div>
                      )}
                    </div>

                    <label className="form-field-stack">
                      <span>Workout Date (tap to change — defaults to tomorrow)</span>
                      <input
                        type="date"
                        required
                        value={schedForm.date}
                        onChange={(e) => setSchedForm({ ...schedForm, date: e.target.value })}
                      />
                    </label>

                    <div className="meas-grid">
                      <label>
                        <span>Duration min (Optional)</span>
                        <input
                          type="number"
                          min="10"
                          max="240"
                          placeholder="45"
                          value={schedForm.durationMin}
                          onChange={(e) => setSchedForm({ ...schedForm, durationMin: e.target.value })}
                        />
                      </label>
                      <label>
                        <span>Coach Note (Optional)</span>
                        <input
                          type="text"
                          placeholder="Optional cue"
                          value={schedForm.trainerNote}
                          onChange={(e) => setSchedForm({ ...schedForm, trainerNote: e.target.value })}
                        />
                      </label>
                    </div>

                    <button
                      className="modal-submit"
                      type="submit"
                      disabled={savingSched || !schedForm.clientId || !schedForm.planId}
                    >
                      {savingSched ? "Scheduling..." : "Schedule Workout"}
                    </button>
                  </form>
                )}

                {modal === "exercise" && (
                  <form className="modal-form" onSubmit={handleCreateExercise}>
                    <label className="form-field-stack">
                      <span>Exercise Name</span>
                      <input
                        type="text"
                        required
                        placeholder="e.g. Incline Dumbbell Press"
                        value={exForm.name}
                        onChange={(e) => setExForm({ ...exForm, name: e.target.value })}
                      />
                    </label>
                    <label className="form-field-stack">
                      <span>Muscle Group</span>
                      <select
                        value={exForm.muscleGroup}
                        onChange={(e) => setExForm({ ...exForm, muscleGroup: e.target.value })}
                      >
                        {["Chest", "Back", "Legs", "Shoulders", "Arms", "Core", "Cardio", "Full Body"].map((m) => (
                          <option key={m} value={m}>
                            {m}
                          </option>
                        ))}
                      </select>
                    </label>
                    <label className="form-field-stack">
                      <span>Equipment (optional)</span>
                      <input
                        type="text"
                        placeholder="Barbell, Dumbbell, Cable..."
                        value={exForm.equipment}
                        onChange={(e) => setExForm({ ...exForm, equipment: e.target.value })}
                      />
                    </label>
                    <button className="modal-submit" type="submit" disabled={savingEx}>
                      {savingEx ? "Saving..." : "Add Exercise & Sync to Plans"}
                    </button>
                  </form>
                )}

                {modal === "plan" && (
                  <form className="modal-form" onSubmit={handleCreatePlan}>
                    <label className="form-field-stack">
                      <span>Plan Title</span>
                      <input
                        type="text"
                        required
                        placeholder="e.g. Push Day — Hypertrophy"
                        value={planForm.title}
                        onChange={(e) => setPlanForm({ ...planForm, title: e.target.value })}
                      />
                    </label>
                    <label className="form-field-stack">
                      <span>Assign to Client (optional)</span>
                      <select
                        value={planForm.clientId}
                        onChange={(e) => setPlanForm({ ...planForm, clientId: e.target.value })}
                      >
                        <option value="">Reusable Template (all clients)</option>
                        {clients.map((c) => (
                          <option key={c.id} value={c.id}>
                            {c.fullName}
                          </option>
                        ))}
                      </select>
                    </label>
                    <label className="form-field-stack">
                      <span>Plan Notes (optional)</span>
                      <input
                        type="text"
                        placeholder="Warm up 10 mins before working sets"
                        value={planForm.notes}
                        onChange={(e) => setPlanForm({ ...planForm, notes: e.target.value })}
                      />
                    </label>

                    <div className="trainer-plan-adder">
                      <select value={selectedExId} onChange={(e) => setSelectedExId(e.target.value)}>
                        {exercises.length === 0 ? (
                          <option value="">Add exercises first</option>
                        ) : (
                          exercises.map((ex) => (
                            <option key={ex.id} value={ex.id}>
                              {ex.name} ({ex.muscleGroup})
                            </option>
                          ))
                        )}
                      </select>
                      <button type="button" className="trainer-btn-primary" onClick={handleAddExerciseToPlan}>
                        + Add
                      </button>
                    </div>

                    {planExercises.length > 0 && (
                      <div className="modal-list">
                        {planExercises.map((pe, idx) => (
                          <div key={idx} className="modal-item">
                            <div className="modal-row-top">
                              <strong>
                                {idx + 1}. {pe.name}
                              </strong>
                              <button
                                type="button"
                                className="icon-del"
                                onClick={() => setPlanExercises((prev) => prev.filter((_, i) => i !== idx))}
                                aria-label="Remove exercise"
                              >
                                <Icon name="trash" size={14} />
                              </button>
                            </div>
                            <div className="exercise-log-inputs">
                              <label>
                                <span>Sets</span>
                                <input
                                  type="number"
                                  min="1"
                                  value={pe.targetSets}
                                  onChange={(e) => {
                                    const next = [...planExercises];
                                    next[idx] = { ...pe, targetSets: e.target.value };
                                    setPlanExercises(next);
                                  }}
                                />
                              </label>
                              <label>
                                <span>Reps</span>
                                <input
                                  type="text"
                                  value={pe.targetReps}
                                  onChange={(e) => {
                                    const next = [...planExercises];
                                    next[idx] = { ...pe, targetReps: e.target.value };
                                    setPlanExercises(next);
                                  }}
                                />
                              </label>
                              <label>
                                <span>Rest (s)</span>
                                <input
                                  type="number"
                                  min="0"
                                  value={pe.restSeconds}
                                  onChange={(e) => {
                                    const next = [...planExercises];
                                    next[idx] = { ...pe, restSeconds: e.target.value };
                                    setPlanExercises(next);
                                  }}
                                />
                              </label>
                            </div>
                          </div>
                        ))}
                      </div>
                    )}

                    <button className="modal-submit" type="submit" disabled={savingPlan || planExercises.length === 0}>
                      {savingPlan ? "Saving..." : "Save Workout Plan"}
                    </button>
                  </form>
                )}

                {modal === "clientDetail" &&
                  (loadingDetail || !clientDetail ? (
                    <p className="muted-note">Loading client analytics &amp; records...</p>
                  ) : (
                    <div className="modal-stack">
                      <div className="modal-item">
                        <div className="modal-row-top">
                          <strong>{clientDetail.profile.memberCode}</strong>
                          <span className={`pill ${clientDetail.membership.active ? "pill-active" : ""}`}>
                            {clientDetail.membership.active ? clientDetail.membership.planName : "Inactive"}
                          </span>
                        </div>
                        <p>{clientDetail.profile.email}</p>
                        {clientDetail.profile.phone && <small>Phone: {clientDetail.profile.phone}</small>}
                        <small>
                          {[
                            clientDetail.profile.age ? `Age ${clientDetail.profile.age}` : null,
                            clientDetail.profile.heightCm ? `${clientDetail.profile.heightCm} cm` : null,
                            clientDetail.profile.sex || null,
                          ]
                            .filter(Boolean)
                            .join(" · ") || "Profile details pending"}
                        </small>
                        {clientDetail.profile.goals && <small>Goals: {clientDetail.profile.goals}</small>}
                        <div className="client-report-note" style={{ marginTop: 8 }}>
                          <Icon name="clipboard" size={14} />
                          <span>
                            <strong>Medical Conditions:</strong>{" "}
                            {clientDetail.profile.medicalNotes && clientDetail.profile.medicalNotes.trim()
                              ? clientDetail.profile.medicalNotes
                              : "None reported"}
                          </span>
                        </div>
                        <div className="modal-actions">
                          <button
                            onClick={() =>
                              handleToggleMembership(clientDetail.profile.id, !clientDetail.membership.active)
                            }
                          >
                            {clientDetail.membership.active ? "Deactivate Plan" : "Activate 30d Plan"}
                          </button>
                          <button onClick={() => openScheduleModal(clientDetail.profile.id)}>
                            Schedule Workout
                          </button>
                        </div>
                      </div>

                      <div className="client-analytics-grid">
                        <div className="analytics-kpi">
                          <small>Workouts</small>
                          <strong>{clientDetail.analytics.totalSessions}</strong>
                        </div>
                        <div className="analytics-kpi">
                          <small>Total Volume</small>
                          <strong>{Number(clientDetail.analytics.totalVolumeKg).toLocaleString()} kg</strong>
                        </div>
                        <div className="analytics-kpi">
                          <small>Attendance</small>
                          <strong>
                            {clientDetail.analytics.monthAttendanceDays}/{clientDetail.analytics.daysElapsedInMonth}d (
                            {clientDetail.analytics.attendancePct}%)
                          </strong>
                        </div>
                        <div className="analytics-kpi">
                          <small>Current Weight</small>
                          <strong>
                            {clientDetail.analytics.currentWeightKg != null
                              ? `${clientDetail.analytics.currentWeightKg} kg`
                              : "—"}
                            {clientDetail.analytics.weightDeltaKg != null && (
                              <em>
                                {" "}
                                ({clientDetail.analytics.weightDeltaKg > 0 ? "+" : ""}
                                {clientDetail.analytics.weightDeltaKg})
                              </em>
                            )}
                          </strong>
                        </div>
                      </div>

                      {clientDetail.analytics.weightHistory.length > 0 && (() => {
                        const wh = clientDetail.analytics.weightHistory;
                        const minW = Math.min(...wh.map((w) => Number(w.weightKg)));
                        const maxW = Math.max(...wh.map((w) => Number(w.weightKg)));
                        const range = Math.max(1, maxW - minW);
                        return (
                          <div className="modal-item">
                            <strong>Weight Trend</strong>
                            <div className="weight-chart">
                              {wh.map((entry) => {
                                const pct = Math.round(((Number(entry.weightKg) - minW) / range) * 60 + 28);
                                return (
                                  <div key={entry.id} className="weight-bar-col">
                                    <span className="bar-value">{entry.weightKg}</span>
                                    <div className="bar-track">
                                      <span className="bar-fill" style={{ height: `${pct}%` }} />
                                    </div>
                                    <span className="bar-date">{entry.dateLabel}</span>
                                  </div>
                                );
                              })}
                            </div>
                          </div>
                        );
                      })()}

                      <div className="modal-list">
                        <h4>Body Measurements ({clientDetail.measurements.length})</h4>
                        {clientDetail.measurements.length === 0 ? (
                          <p className="muted-note">No measurements logged by client yet.</p>
                        ) : (
                          clientDetail.measurements.map((m) => (
                            <div key={m.id} className="modal-item">
                              <div className="modal-row-top">
                                <strong>{m.dateLabel}</strong>
                              </div>
                              <div className="meas-summary-grid">
                                <div className="meas-chip">
                                  <span>Chest</span>
                                  <strong>{m.chestCm != null ? `${m.chestCm} cm` : "—"}</strong>
                                </div>
                                <div className="meas-chip">
                                  <span>Waist</span>
                                  <strong>{m.waistCm != null ? `${m.waistCm} cm` : "—"}</strong>
                                </div>
                                <div className="meas-chip">
                                  <span>Arms</span>
                                  <strong>{m.armsCm != null ? `${m.armsCm} cm` : "—"}</strong>
                                </div>
                                <div className="meas-chip">
                                  <span>Hips</span>
                                  <strong>{m.hipsCm != null ? `${m.hipsCm} cm` : "—"}</strong>
                                </div>
                                <div className="meas-chip">
                                  <span>Thighs</span>
                                  <strong>{m.thighsCm != null ? `${m.thighsCm} cm` : "—"}</strong>
                                </div>
                              </div>
                              {m.notes && <small>Note: {m.notes}</small>}
                            </div>
                          ))
                        )}
                      </div>

                      <div className="modal-list">
                        <h4>Progress Photos ({clientDetail.photos.length})</h4>
                        {clientDetail.photos.length === 0 ? (
                          <p className="muted-note">No progress photos sent yet.</p>
                        ) : (
                          <div className="photo-grid">
                            {clientDetail.photos.map((p) => (
                              <div key={p.id} className="photo-card">
                                <button
                                  type="button"
                                  className="photo-thumb"
                                  onClick={() =>
                                    openLightbox({ url: p.downloadUrl, label: p.label, dateLabel: p.dateLabel })
                                  }
                                >
                                  <img src={p.downloadUrl} alt={p.label} />
                                </button>
                                <div className="photo-meta">
                                  <div>
                                    <strong>{p.label}</strong>
                                    <small>{p.dateLabel}</small>
                                  </div>
                                </div>
                              </div>
                            ))}
                          </div>
                        )}
                      </div>

                      <div className="modal-list">
                        <h4>Health Reports ({clientDetail.reports.length})</h4>
                        {clientDetail.reports.length === 0 ? (
                          <p className="muted-note">No health reports uploaded yet.</p>
                        ) : (
                          clientDetail.reports.map((r) => (
                            <div key={r.id} className="modal-item modal-row-top">
                              <div>
                                <strong>{r.label}</strong>
                                <small>
                                  {r.fileName} · {r.dateLabel}
                                </small>
                              </div>
                              <a className="pill-link" href={r.downloadUrl} target="_blank" rel="noreferrer">
                                View
                              </a>
                            </div>
                          ))
                        )}
                      </div>

                      {clientDetail.sessions.length > 0 && (
                        <div className="modal-list">
                          <h4>Workout History ({clientDetail.sessions.length})</h4>
                          {clientDetail.sessions.map((s) => (
                            <div key={s.sessionId} className="modal-item modal-row-top">
                              <div>
                                <strong>{s.title}</strong>
                                <small>
                                  {s.dateLabel} · {s.exerciseCount} exercises · {s.totalSets} sets
                                </small>
                              </div>
                              <span className="pill">{Number(s.totalVolumeKg).toLocaleString()} kg</span>
                            </div>
                          ))}
                        </div>
                      )}
                    </div>
                  ))}

                {modal === "videoPlayer" && playingVideo && (
                  <div className="video-embed-wrap">
                    <iframe
                      src={`https://www.youtube-nocookie.com/embed/${playingVideo.youtubeId}?autoplay=1&rel=0&modestbranding=1`}
                      title={playingVideo.title}
                      allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
                      allowFullScreen
                    />
                  </div>
                )}
              </div>
            </div>
          </div>
        )}

        {lightboxPhoto && (
          <div className="photo-lightbox" onClick={closeLightbox} role="dialog" aria-modal="true">
            <div className="photo-lightbox-top" onClick={(e) => e.stopPropagation()}>
              <div>
                <strong>{lightboxPhoto.label}</strong>
                {lightboxPhoto.dateLabel && <small>{lightboxPhoto.dateLabel}</small>}
              </div>
              <div className="photo-lightbox-actions">
                <a className="pill-link" href={lightboxPhoto.url} download>
                  Download
                </a>
                <button type="button" className="icon-button" onClick={closeLightbox} aria-label="Close photo">
                  <Icon name="close" size={18} />
                </button>
              </div>
            </div>
            <div className="photo-lightbox-body" onClick={(e) => e.stopPropagation()}>
              <img src={lightboxPhoto.url} alt={lightboxPhoto.label} />
            </div>
          </div>
        )}

        <div className={`toast ${toast ? "show" : ""}`} role="status">
          {toast}
        </div>
      </main>
    </div>
  );
}
