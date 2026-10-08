import { Link } from "react-router-dom";
import "./HomePage.css";

export default function HomePage() {
  return (
    <div className="home">
      <h2 className="home__title">Home</h2>
      <section className="home__hero">
        <h3 className="home__heading">Lost something? Found something?</h3>
        <p className="home__subtext">
          Post an item or look through the reports.
        </p>
        <div className="home__actions">
          <Link to="/report?type=lost" className="btn btn--gold">
            Report a lost item
          </Link>
          <Link to="/report?type=found" className="btn btn--gold">
            Report a found item
          </Link>
          <Link to="/browse" className="btn btn--blue">
            Browse items
          </Link>
          <Link to="/my-reports" className="btn btn--outline">
            My Reports
          </Link>
        </div>
        <p className="home__steps">
          Post a report &gt; check matches &gt; arrange a return.
          <br />
          Close your report after the item is returned.
        </p>
      </section>
    </div>
  );
}
