import { Link } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import { FlakeIcon, LockIcon, MailIcon } from "../components/Icons";
import { Ornaments } from "../components/Ornaments";

const features = [
  {
    icon: <MailIcon />,
    title: "Sealed with a code",
    body: "Every card leaves the workshop locked. Only the person holding your one-time code can break the seal.",
  },
  {
    icon: <FlakeIcon />,
    title: "A reveal worth the wait",
    body: "No plain inbox. Your message opens inside a snow-dusted card, with a little theatre on the way in.",
  },
  {
    icon: <LockIcon />,
    title: "Private by design",
    body: "Cards are tied to your account, codes are stored hashed, and wrong guesses are throttled. Quietly secure.",
  },
];

export function HomePage() {
  const { user } = useAuth();

  return (
    <div className="page home">
      <Ornaments />

      <section className="hero">
        <div className="hero-copy">
          <p className="eyebrow">Sealed with a code · Opened with joy</p>
          <h1>
            Send a little <em>winter magic</em> this Christmas.
          </h1>
          <p className="lede">
            Write a card, tuck it behind a secret code, and send the link to someone you love. They
            unseal it in a flurry of snow — no account required on their end.
          </p>

          <div className="hero-actions">
            {user ? (
              <Link className="btn btn-primary" to="/dashboard">
                Write a card
              </Link>
            ) : (
              <Link className="btn btn-primary" to="/register">
                Start sending
              </Link>
            )}
            <Link className="btn btn-ghost" to={user ? "/dashboard" : "/login"}>
              {user ? "Your workshop" : "I have an account"}
            </Link>
          </div>

          <p className="hero-note">Free, private, and finished before the pudding is served.</p>
        </div>

        <div className="hero-art" aria-hidden="true">
          <div className="bauble-cord" />
          <div className="bauble">
            <div className="bauble-shine" />
            <span className="bauble-flake">❄</span>
          </div>
          <div className="bauble-shadow" />
        </div>
      </section>

      <section className="features" aria-label="Why Evergreen and Ink">
        {features.map((feature) => (
          <article className="feature-card panel" key={feature.title}>
            <span className="feature-icon" aria-hidden="true">
              {feature.icon}
            </span>
            <h2>{feature.title}</h2>
            <p>{feature.body}</p>
          </article>
        ))}
      </section>

      <section className="steps panel" aria-label="How it works">
        <h2 className="steps-title">Three little steps</h2>
        <ol>
          <li>
            <span className="step-number">1</span>
            <div>
              <h3>Write the card</h3>
              <p>Add your recipient's name, their email, and the words you want them to keep.</p>
            </div>
          </li>
          <li>
            <span className="step-number">2</span>
            <div>
              <h3>Seal it</h3>
              <p>We generate a one-time access code. Share the link and the code with your recipient.</p>
            </div>
          </li>
          <li>
            <span className="step-number">3</span>
            <div>
              <h3>Watch it land</h3>
              <p>They enter the code, the snow falls, and the card opens. You'll see when it was read.</p>
            </div>
          </li>
        </ol>
      </section>

      <section className="home-cta">
        <h2>Someone is waiting for a little warmth.</h2>
        <Link className="btn btn-primary" to={user ? "/dashboard" : "/register"}>
          {user ? "Write another card" : "Create your first card"}
        </Link>
      </section>
    </div>
  );
}
