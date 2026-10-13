/*
 * Same API as TextField. `options` is a list of strings; `placeholder` is the
 * empty first option (value ""), so "required" checks can test for "".
 */
export default function SelectField({
  label,
  name,
  value,
  onChange,
  options,
  error,
  placeholder = "Select...",
  ...rest
}) {
  return (
    <div className="field">
      <label htmlFor={name}>{label}</label>
      <select
        id={name}
        name={name}
        value={value}
        onChange={onChange}
        aria-invalid={Boolean(error)}
        {...rest}
      >
        <option value="">{placeholder}</option>
        {options.map((option) => (
          <option key={option} value={option}>
            {option}
          </option>
        ))}
      </select>
      {error && <p className="field__error">{error}</p>}
    </div>
  );
}
