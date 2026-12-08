import { Link } from "react-router-dom";

export function NotFoundPage() {
  return (
    <div className="page not-found">
      <p className="eyebrow">Lost in the snow</p>
      <h1>This page has drifted away.</h1>
      <p className="lede">The link may be mistyped, or the card may have melted.</p>
      <Link className="btn btn-primary" to="/">
        Back to the fireplace
      </Link>
    </div>
  );
}
