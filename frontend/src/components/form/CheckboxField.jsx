export default function CheckboxField({ label, name, checked, onChange, hint, error, ...rest }) {
  return (
    <div className="field field--checkbox">
      <label htmlFor={name} className="checkbox-label">
        <input
          id={name}
          name={name}
          type="checkbox"
          checked={checked}
          onChange={onChange}
          aria-invalid={Boolean(error)}
          {...rest}
        />
        <span>{label}</span>
      </label>
      {hint && <p className="field__hint">{hint}</p>}
      {error && <p className="field__error">{error}</p>}
    </div>
  );
}
