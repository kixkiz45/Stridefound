// Same API as TextField, rendering a textarea.
export default function TextAreaField({ label, name, value, onChange, error, rows = 4, ...rest }) {
  return (
    <div className="field">
      <label htmlFor={name}>{label}</label>
      <textarea
        id={name}
        name={name}
        value={value}
        onChange={onChange}
        rows={rows}
        aria-invalid={Boolean(error)}
        {...rest}
      />
      {error && <p className="field__error">{error}</p>}
    </div>
  );
}
