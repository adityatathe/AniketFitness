import { useEffect, useState } from "react";
import BrandLogo from "./BrandLogo";
import Icon from "./components/Icon";

export default function WatchVideoScreen({
  shareId,
  dark,
  onToggleDark,
}: {
  shareId: string;
  dark: boolean;
  onToggleDark: () => void;
}) {
  const [youtubeId, setYoutubeId] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    fetch(`/api/client/videos/${shareId}/play`, { credentials: "same-origin" })
      .then(async (res) => {
        const json = (await res.json().catch(() => ({}))) as { youtubeId?: string; message?: string };
        if (!res.ok || !json.youtubeId) {
          throw new Error(json.message || "This video link has expired or is unavailable.");
        }
        return json.youtubeId;
      })
      .then((id) => {
        if (active) setYoutubeId(id);
      })
      .catch((err) => {
        if (active) setError(err instanceof Error ? err.message : "Could not load video.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [shareId]);

  const handleBack = () => {
    if (window.opener) {
      window.close();
    } else {
      window.location.href = "/client/shared-videos";
    }
  };

  return (
    <div className={dark ? "app dark" : "app light"}>
      <main className="phone-shell watch-screen">
        <header className="topbar">
          <BrandLogo />
          <div className="header-actions">
            <button className="pill-link" onClick={handleBack} type="button">
              Close Player
            </button>
            <button
              className="icon-button"
              onClick={onToggleDark}
              aria-label={dark ? "Switch to light mode" : "Switch to dark mode"}
              type="button"
            >
              <Icon name={dark ? "sun" : "moon"} size={18} />
            </button>
          </div>
        </header>

        <div className="screen-title">
          <span className="section-kicker">Private Coach Session · 24h Access</span>
          <div>
            <h1>Training Video</h1>
            <span className="pill">Restricted View</span>
          </div>
          <p>Protected playback inside AniketFitness</p>
        </div>

        {loading ? (
          <div className="empty-card">
            <div className="loading-spinner" />
            <p>Verifying video access...</p>
          </div>
        ) : error ? (
          <div className="empty-card">
            <h3>Access Unavailable</h3>
            <p>{error}</p>
            <button className="screen-primary" onClick={handleBack} type="button">
              <span>Back to Videos</span>
              <Icon name="arrow" size={18} />
            </button>
          </div>
        ) : (
          <div
            className="watch-player-shell"
            onContextMenu={(e) => e.preventDefault()}
          >
            <div className="video-embed-wrap watch-player-frame">
              <iframe
                src={`https://www.youtube-nocookie.com/embed/${youtubeId}?autoplay=1&rel=0&modestbranding=1&iv_load_policy=3&playsinline=1&disablekb=0`}
                title="Private Coaching Video"
                allow="accelerometer; autoplay; encrypted-media; gyroscope; picture-in-picture"
                referrerPolicy="strict-origin-when-cross-origin"
              />
              <div className="watch-top-shield" aria-hidden="true" />
              <div className="watch-corner-shield" aria-hidden="true" />
            </div>
            <p className="muted-note">
              This coaching video is shared privately for 24 hours. External sharing and YouTube redirects are disabled.
            </p>
          </div>
        )}
      </main>
    </div>
  );
}
