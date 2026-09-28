export default function TextField({ label, name, type = "text", value, onChange, error, ...rest }) {
  return (
    <div className="field">
      <label htmlFor={name}>{label}</label>
      <input
        id={name}
        name={name}
        type={type}
        value={value}
        onChange={onChange}
        aria-invalid={Boolean(error)}
        {...rest}
      />
      {error && <p className="field__error">{error}</p>}
    </div>
  );
}
