export default function BrandLogo({
  compact = false,
  showName = false,
}: {
  compact?: boolean;
  showName?: boolean;
}) {
  return (
    <div className={`brand-logo ${compact ? "brand-logo--compact" : ""}`} aria-label="AniketFitness">
      <span className="brand-logo__mark" aria-hidden="true">
        <span className="brand-logo__bar" />
        <span className="brand-logo__a">A</span>
        <span className="brand-logo__bar" />
      </span>
      {showName && (
        <span className="brand-logo__name">
          Aniket<span>Fitness</span>
        </span>
      )}
    </div>
  );
}
