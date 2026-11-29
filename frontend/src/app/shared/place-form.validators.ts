import { AbstractControl, FormControl, FormGroup, ValidationErrors, ValidatorFn, Validators } from '@angular/forms';
import { PlaceChoice, PlaceNameDto, PlaceNameRequest, PlaceParentDto, PlaceParentRequest } from '../api/place.model';
import { optionalText } from './person-form.validators';

/** The longest place name the backend accepts; matches `PlaceName.MAX_LENGTH`. */
export const PLACE_NAME_MAX_LENGTH = 200;

/** A language tag such as `el`, `de-AT`, or `sr-Latn`; matches the backend's check. */
export const LANGUAGE_TAG = /^[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8})*$/;

/** The controls of one name row: the name, its language, and the years it was used. */
export interface PlaceNameControls {
  name: FormControl<string>;
  language: FormControl<string>;
  fromYear: FormControl<number | null>;
  toYear: FormControl<number | null>;
}

/** The controls of one parent row: the containing place and the years it contained this one. */
export interface PlaceParentControls {
  parent: FormControl<PlaceChoice | null>;
  fromYear: FormControl<number | null>;
  toYear: FormControl<number | null>;
}

/**
 * Requires text that isn't only spaces; `Validators.required` accepts `"   "`.
 *
 * @param control the text control
 * @returns `{ required: true }` when the text is blank, otherwise `null`
 */
export const notBlankValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  if (String(control.value ?? '').trim() === '') {
    return {required: true};
  }

  return null;
};

/**
 * Checks a group with `fromYear` and `toYear` controls: the range can't end before it starts.
 *
 * @param group the group holding both year controls
 * @returns `{ yearOrder: true }` when both are set and reversed, otherwise `null`
 */
export const yearRangeValidator: ValidatorFn = (group: AbstractControl): ValidationErrors | null => {
  const from = group.get('fromYear')?.value as number | null;
  const to = group.get('toYear')?.value as number | null;
  if (from !== null && to !== null && from > to) {
    return {yearOrder: true};
  }

  return null;
};

/**
 * Builds a year control: empty means an open end.
 *
 * @param year the starting year, or `undefined` for empty
 * @returns the control
 */
function yearControl(year?: number): FormControl<number | null> {
  return new FormControl<number | null>(year ?? null, [Validators.min(1), Validators.max(9999)]);
}

/**
 * Builds a name row, empty or filled from a saved name.
 *
 * @param name the saved name to show, or `undefined` for an empty row
 * @returns the form group for one name
 */
export function placeNameGroup(name?: PlaceNameDto): FormGroup<PlaceNameControls> {
  return new FormGroup<PlaceNameControls>(
    {
      name: new FormControl(name?.name ?? '', {
        nonNullable: true,
        validators: [notBlankValidator, Validators.maxLength(PLACE_NAME_MAX_LENGTH)],
      }),
      language: new FormControl(name?.language ?? '', {
        nonNullable: true,
        validators: Validators.pattern(LANGUAGE_TAG),
      }),
      fromYear: yearControl(name?.fromYear),
      toYear: yearControl(name?.toYear),
    },
    {validators: yearRangeValidator},
  );
}

/**
 * Builds a parent row, empty or filled from a saved parent link.
 *
 * @param parent the saved parent link to show, or `undefined` for an empty row
 * @returns the form group for one parent
 */
export function placeParentGroup(parent?: PlaceParentDto): FormGroup<PlaceParentControls> {
  return new FormGroup<PlaceParentControls>(
    {
      parent: new FormControl<PlaceChoice | null>(parent ? { id: parent.parentId } : null, Validators.required),
      fromYear: yearControl(parent?.fromYear),
      toYear: yearControl(parent?.toYear),
    },
    {validators: yearRangeValidator},
  );
}

/**
 * Converts a name row into the request shape.
 *
 * @param value the row's raw value
 * @returns the name, trimmed, with unknown parts left out
 */
export function toPlaceNameRequest(value: FormGroup<PlaceNameControls>['value']): PlaceNameRequest {
  return {
    name: (value.name ?? '').trim(),
    language: optionalText(value.language ?? ''),
    fromYear: value.fromYear ?? undefined,
    toYear: value.toYear ?? undefined,
  };
}

/**
 * Converts a parent row into the request shape. Only call it on a valid row, which always has a parent.
 *
 * @param value the row's raw value
 * @returns the parent link, with open ends left out
 */
export function toPlaceParentRequest(value: FormGroup<PlaceParentControls>['value']): PlaceParentRequest {
  return {
    parentId: value.parent?.id ?? '',
    fromYear: value.fromYear ?? undefined,
    toYear: value.toYear ?? undefined,
  };
}
