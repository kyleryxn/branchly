import { Component, effect, inject, input, output, signal, untracked } from '@angular/core';
import { FormArray, FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { PlacesApi } from '../../../api/places.api';
import { PLACE_TYPES, PlaceDetailDto, PlaceType, SavePlaceRequest } from '../../../api/place.model';
import { PlacePicker } from '../../place-picker/place-picker';
import { optionalText } from '../../../shared/person-form.validators';
import {
  LANGUAGE_TAG,
  notBlankValidator,
  PLACE_NAME_MAX_LENGTH,
  PlaceNameControls,
  placeNameGroup,
  PlaceParentControls,
  placeParentGroup,
  toPlaceNameRequest,
  toPlaceParentRequest,
} from '../../../shared/place-form.validators';
import { problemMessage } from '../../../shared/problem-message';

/** A form that adds a place to the gazetteer, or edits one, with its names and parents over time. */
@Component({
  imports: [ReactiveFormsModule, PlacePicker],
  selector: 'app-place-form',
  styleUrl: './place-form.scss',
  templateUrl: './place-form.html',
})
export class PlaceForm {
  private readonly api = inject(PlacesApi);

  protected readonly types = PLACE_TYPES;

  /** The place to edit, or `undefined` to add a new one. */
  readonly placeId = input<string | undefined>(undefined);

  /** Emits the saved place after the backend accepts it. */
  readonly saved = output<PlaceDetailDto>();

  /** The form's controls; the two arrays hold one group per name or parent row. */
  protected readonly form = new FormGroup({
    type: new FormControl<PlaceType>('TOWN', {nonNullable: true}),
    primaryName: new FormControl('', {
      nonNullable: true,
      validators: [notBlankValidator, Validators.maxLength(PLACE_NAME_MAX_LENGTH)],
    }),
    primaryLanguage: new FormControl('', {nonNullable: true, validators: Validators.pattern(LANGUAGE_TAG)}),
    parents: new FormArray<FormGroup<PlaceParentControls>>([]),
    alternateNames: new FormArray<FormGroup<PlaceNameControls>>([]),
  });

  /** Whether a save is in flight; disables the submit button so it can't be sent twice. */
  protected readonly saving = signal(false);

  /** The backend's reason the last load or save failed, or `undefined`. */
  protected readonly serverError = signal<string | undefined>(undefined);

  constructor() {
    // Load the place whenever the page picks another one; untracked keeps the load's own reads out of the effect.
    effect(() => {
      const placeId = this.placeId();
      untracked(() => this.load(placeId));
    });
  }

  /** Adds an empty parent row. */
  protected addParent(): void {
    this.form.controls.parents.push(placeParentGroup());
  }

  /**
   * Removes a parent row.
   *
   * @param index the row's position
   */
  protected removeParent(index: number): void {
    this.form.controls.parents.removeAt(index);
  }

  /** Adds an empty name row. */
  protected addName(): void {
    this.form.controls.alternateNames.push(placeNameGroup());
  }

  /**
   * Removes a name row.
   *
   * @param index the row's position
   */
  protected removeName(index: number): void {
    this.form.controls.alternateNames.removeAt(index);
  }

  /** Validates the form and, if it's valid, adds or replaces the place. */
  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.saving.set(true);
    this.serverError.set(undefined);

    const placeId = this.placeId();
    const request = this.toRequest();
    const save = placeId ? this.api.update(placeId, request) : this.api.create(request);

    save.subscribe({
      next: (place) => {
        this.saving.set(false);
        if (!placeId) {
          this.clear();
        }

        this.saved.emit(place);
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.serverError.set(problemMessage(error, "Couldn't save this place."));
      },
    });
  }

  /**
   * Fills the form with a saved place, or empties it for a new one.
   *
   * @param placeId the place to edit, or `undefined`
   */
  private load(placeId: string | undefined): void {
    this.serverError.set(undefined);
    if (!placeId) {
      this.clear();
      return;
    }

    this.api.get(placeId).subscribe({
      next: (place) => this.fill(place),
      error: (error: unknown) => this.serverError.set(problemMessage(error, "Couldn't load this place.")),
    });
  }

  /** Empties the form, including every name and parent row. */
  private clear(): void {
    this.form.reset();
    this.form.controls.parents.clear();
    this.form.controls.alternateNames.clear();
  }

  /**
   * Shows a saved place in the form, one row per name and parent.
   *
   * @param place the saved place
   */
  private fill(place: PlaceDetailDto): void {
    this.clear();
    this.form.patchValue({
      type: place.type,
      primaryName: place.primaryName.name,
      primaryLanguage: place.primaryName.language ?? '',
    });
    place.parents.forEach((parent) => this.form.controls.parents.push(placeParentGroup(parent)));
    place.alternateNames.forEach((name) => this.form.controls.alternateNames.push(placeNameGroup(name)));
  }

  /**
   * Builds the request body from the form.
   *
   * @returns the request body
   */
  private toRequest(): SavePlaceRequest {
    const value = this.form.getRawValue();
    return {
      type: value.type,
      primaryName: {name: value.primaryName.trim(), language: optionalText(value.primaryLanguage)},
      parents: value.parents.map(toPlaceParentRequest),
      alternateNames: value.alternateNames.map(toPlaceNameRequest),
    };
  }
}
