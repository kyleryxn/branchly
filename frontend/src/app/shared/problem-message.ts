import { HttpErrorResponse } from '@angular/common/http';

/** Statuses meaning the backend couldn't be reached: no connection, or the dev proxy's gateway errors. */
const UNREACHABLE = [0, 502, 503, 504];

/**
 * Turns a failed request into a message for the user.
 *
 * The backend answers errors with RFC 9457 problem details (`application/problem+json`), whose
 * `detail` says what went wrong, such as "A date must include a year". That text is shown as is.
 *
 * @param error the error from `HttpClient`
 * @param fallback the message to show when the response has no `detail`
 * @returns the message to show
 */
export function problemMessage(error: unknown, fallback: string): string {
  if (!(error instanceof HttpErrorResponse)) {
    return fallback;
  }

  const detail: unknown = error.error?.detail;
  const hasDetail = typeof detail === 'string' && detail.trim() !== '';

  // The backend itself sends a 503 with a detail when a service it uses is down, such as GeoNames; the
  // dev proxy's 503 has none.
  const backendUnavailable = error.status === 503 && hasDetail;

  if (UNREACHABLE.includes(error.status) && !backendUnavailable) {
    return "Couldn't reach the server. Check that the backend is running.";
  }

  if (hasDetail) {
    return detail as string;
  }

  return fallback;
}
