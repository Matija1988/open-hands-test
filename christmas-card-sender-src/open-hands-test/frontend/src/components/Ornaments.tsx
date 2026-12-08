/** Decorative hanging baubles; purely presentational. */
export function Ornaments() {
  return (
    <div className="ornaments" aria-hidden="true">
      {[0, 1, 2, 3, 4].map((index) => (
        <span key={index} className={`ornament ornament-${index + 1}`}>
          <span className="ornament-cord" />
          <span className="ornament-bulb" />
        </span>
      ))}
    </div>
  );
}
