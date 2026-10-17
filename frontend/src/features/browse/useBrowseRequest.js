import { useEffect, useState } from "react";

// Ignore old responses after the search changes or the page closes.
export function useBrowseRequest(load, input) {
  const [result, setResult] = useState(null);
  useEffect(() => {
    let current = true;
    async function run() {
      try {
        const data = await load(input);
        if (current) setResult({ input, data, error: null });
      } catch (error) {
        if (current) setResult({ input, data: null, error });
      }
    }
    run();
    // The request can still finish, but it should not replace the newer results.
    return () => { current = false; };
  }, [load, input]);

  // Show loading instead of old results while the new request is still running.
  return result?.input === input
    ? { loading: false, data: result.data, error: result.error }
    : { loading: true, data: null, error: null };
}
