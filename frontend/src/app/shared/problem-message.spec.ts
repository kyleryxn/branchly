import { HttpErrorResponse } from '@angular/common/http';
import { problemMessage } from './problem-message';

describe('problemMessage', () => {
  it('Returns the problem detail when the response has one', () => {
    const error = new HttpErrorResponse({
      status: 400,
      error: {
        detail: 'A date must include a year',
      },
    });

    expect(problemMessage(error, 'Fallback')).toBe('A date must include a year');
  });

  it('Returns the fallback when the response has no detail', () => {
    const error = new HttpErrorResponse({
      status: 500,
      error: {
        error: null,
      },
    });

    expect(problemMessage(error, 'Fallback')).toBe('Fallback');
  });

  it('Reports the backend as unreachable when the proxy server returns 502', () => {
    const error = new HttpErrorResponse({
      status: 502,
      error: {
        detail: 'ignored',
      },
    });

    expect(problemMessage(error, 'Fallback')).toBe(
      "Couldn't reach the server. Check that the backend is running.",
    );
  });

  it("Returns the backend's detail for a 503 that has one, such as GeoNames not being set up", () => {
    const error = new HttpErrorResponse({
      status: 503,
      error: {
        detail: "GeoNames isn't set up.",
      },
    });

    expect(problemMessage(error, 'Fallback')).toBe("GeoNames isn't set up.");
  });

  it('Returns the fallback when the error is not an HTTP error', () => {
    expect(problemMessage(new Error('boom'), 'Fallback')).toBe('Fallback');
  });
});
