import { AbstractControl, FormControl, FormGroup, ValidationErrors, ValidatorFn, Validators, } from '@angular/forms';
import { PartialDateRequest } from '../api/tree-graph.model';

/** The controls of a partial-date group: each number is `null` while its input is empty. */
export interface PartialDateControls {
  year: FormControl<number | null>;
  month: FormControl<number | null>;
  day: FormControl<number | null>;
}

/** The value of a partial-date group, as the form reports it. */
export type PartialDateValue = FormGroup<PartialDateControls>['value'];

/**
 * Checks a partial-date group: a month or day needs a year, and a day needs a month.
 *
 * Whether the day exists in that month (30 February) is left to the backend, which answers `400`.
 *
 * @param group the year/month/day group
 * @returns `{ yearRequired: true }`, `{ monthRequired: true }`, or `null` when the date is usable
 */
export const partialDateValidator: ValidatorFn = (group: AbstractControl): ValidationErrors | null => {
  const {year, month, day} = (group as FormGroup<PartialDateControls>).getRawValue();
  if (year === null && (month !== null || day !== null)) {
    return {yearRequired: true};
  }

  if (day !== null && month === null) {
    return {monthRequired: true};
  }

  return null;
};

/**
 * Builds an empty year/month/day group with range checks and {@link partialDateValidator}.
 *
 * @returns the form group for one partial date
 */
export function partialDateGroup(): FormGroup<PartialDateControls> {
  return new FormGroup<PartialDateControls>(
    {
      year: new FormControl<number | null>(null, [Validators.min(1), Validators.max(9999)]),
      month: new FormControl<number | null>(null, [Validators.min(1), Validators.max(12)]),
      day: new FormControl<number | null>(null, [Validators.min(1), Validators.max(31)]),
    },
    {validators: partialDateValidator},
  );
}

/**
 * Converts a partial-date group's value into the request shape.
 *
 * @param value the group's value
 * @returns the date with unknown parts left out, or `undefined` when no year was entered
 */
export function toPartialDateRequest(value: PartialDateValue): PartialDateRequest | undefined {
  if (value.year === null || value.year === undefined) {
    return undefined;
  }

  const date: PartialDateRequest = {year: value.year};
  if (value.month !== null && value.month !== undefined) {
    date.month = value.month;
  }

  if (value.day !== null && value.day !== undefined) {
    date.day = value.day;
  }

  return date;
}

/**
 * Checks a group with `givenName` and `surname` controls: at least one must be filled in.
 *
 * Mirrors the backend's `PersonName` rule, so the user hears about it before a round trip.
 *
 * @param group the form group holding both name controls
 * @returns `{ nameRequired: true }` when both are blank, otherwise `null`
 */
export const nameRequiredValidator: ValidatorFn = (group: AbstractControl): ValidationErrors | null => {
  const givenName = String(group.get('givenName')?.value ?? '').trim();
  const surname = String(group.get('surname')?.value ?? '').trim();
  if (givenName === '' && surname === '') {
    return {nameRequired: true};
  }

  return null;
};

/**
 * Trims a text field and turns blank input into "unknown".
 *
 * @param text the raw input
 * @returns the trimmed text, or `undefined` when it's blank
 */
export function optionalText(text: string): string | undefined {
  const trimmed = text.trim();
  if (trimmed === '') {
    return undefined;
  }

  return trimmed;
}
