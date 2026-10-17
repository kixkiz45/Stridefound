import { CAMPUS_PLACES, CATEGORIES, COLORS } from "../../constants/reportOptions";

// Reuse the same dropdown layout for each filter. Blank means All.
function SelectFilter({ name, label, value, options, onChange, error }) {
  return (
    <div className="browse__field">
      <label htmlFor={`browse-${name}`}>{label}</label>
      <select id={`browse-${name}`} name={name} value={value} onChange={onChange}
        aria-invalid={Boolean(error)} aria-describedby={error ? `browse-${name}-error` : undefined}>
        <option value="">All</option>
        {options.map((option) => {
          const [key, text] = Array.isArray(option) ? option : [option, option];
          return <option key={key} value={key}>{text}</option>;
        })}
      </select>
      {error && <span id={`browse-${name}-error`} className="browse__field-error">{error}</span>}
    </div>
  );
}

export default function BrowseFilters({ values, errors, onChange, onSubmit, onReset, loading }) {
  // Limit locations to the selected campus, or list all locations when no campus is picked.
  const places = values.campus
    ? (CAMPUS_PLACES[values.campus] ?? [])
    : [...new Set(Object.values(CAMPUS_PLACES).flat())];

  // Update the form now; the search runs when Search is clicked or Enter is pressed.
  function change(event) {
    const { name, value } = event.target;
    onChange(name, value);
  }

  return (
    <form className="browse__filters" onSubmit={onSubmit} noValidate aria-label="Search and filters">
      <div className="browse__field browse__keyword">
        <label htmlFor="browse-q">Search items</label>
        <input id="browse-q" name="q" type="search" value={values.q} onChange={change}
          placeholder="Search by item name or description" maxLength={1000}
          aria-invalid={Boolean(errors.q)} aria-describedby={errors.q ? "browse-q-error" : undefined} />
        {errors.q && <span id="browse-q-error" className="browse__field-error">{errors.q}</span>}
      </div>
      <div className="browse__filter-grid">
        <SelectFilter name="side" label="Type" value={values.side} options={[["LOST", "Lost"], ["FOUND", "Found"]]} onChange={change} error={errors.side} />
        <SelectFilter name="category" label="Category" value={values.category} options={CATEGORIES} onChange={change} error={errors.category} />
        <SelectFilter name="color" label="Color" value={values.color} options={COLORS} onChange={change} error={errors.color} />
        <SelectFilter name="campus" label="Campus" value={values.campus} options={Object.keys(CAMPUS_PLACES)} onChange={change} error={errors.campus} />
        <SelectFilter name="place" label="Campus location" value={values.place} options={places} onChange={change} error={errors.place} />
        {[['dateFrom', 'From date'], ['dateTo', 'To date']].map(([name, label]) => (
          <div key={name} className="browse__field">
            <label htmlFor={`browse-${name}`}>{label}</label>
            <input id={`browse-${name}`} name={name} type="date" value={values[name]} onChange={change}
              aria-invalid={Boolean(errors[name])} aria-describedby={errors[name] ? `browse-${name}-error` : undefined} />
            {errors[name] && <span id={`browse-${name}-error`} className="browse__field-error">{errors[name]}</span>}
          </div>
        ))}
      </div>
      <div className="browse__filter-footer">
        <p>Filters apply together. Dates include both the start and end day.</p>
        <div className="browse__actions">
          <button type="submit" className="browse__button browse__button--primary">Search</button>
          <button type="button" className="browse__button" onClick={onReset}>Reset</button>
        </div>
      </div>
      {loading && <span className="browse__sr-only">Updating search results.</span>}
    </form>
  );
}
