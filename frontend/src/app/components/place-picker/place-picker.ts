import { Component, ElementRef, forwardRef, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  ControlValueAccessor,
  FormControl,
  FormGroup,
  NG_VALUE_ACCESSOR,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { catchError, map, of, Subject, switchMap } from 'rxjs';
import { PlacesApi } from '../../api/places.api';
import { GeoNamesPlaceDto, PLACE_TYPES, PlaceChoice, PlaceDetailDto, PlaceSummaryDto, PlaceType } from '../../api/place.model';
import { notBlankValidator, PLACE_NAME_MAX_LENGTH } from '../../shared/place-form.validators';
import { problemMessage } from '../../shared/problem-message';

/** The fewest characters worth searching for; one letter matches nearly every place. */
const MIN_QUERY_LENGTH = 2;

/**
 * Picks a place from the gazetteer by searching its names. Works as a form control whose value is a
 * {@link PlaceChoice}, or `null` when it's empty: `<app-place-picker formControlName="birthPlace" />`.
 *
 * When no match is right, the user can search GeoNames and import a place from there, with its region and
 * country, or add the place by hand with a type and a parent that's picked the same way. If they do neither,
 * the text they typed is kept as the value, unless `allowTyped` is off.
 */
@Component({
  selector: 'app-place-picker',
  imports: [ReactiveFormsModule],
  styleUrl: './place-picker.scss',
  templateUrl: './place-picker.html',
  providers: [{ provide: NG_VALUE_ACCESSOR, useExisting: forwardRef(() => PlacePicker), multi: true }],
  host: { '(document:click)': 'closeIfOutside($event)' },
})
export class PlacePicker implements ControlValueAccessor {
  private readonly api = inject(PlacesApi);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);

  /** The search input's ID, so a page can have several pickers. */
  readonly inputId = input.required<string>();

  /** The text shown on the search input and above the chosen place. */
  readonly label = input('Place');

  /** Whether typed text counts as a value when no place is chosen; off where only a real place will do. */
  readonly allowTyped = input(true);

  /** Every place type, for the new place's type list. */
  protected readonly placeTypes = PLACE_TYPES;

  /** The chosen place, or `undefined` while searching. */
  protected readonly selected = signal<PlaceSummaryDto | undefined>(undefined);

  /** The search input's text. */
  protected readonly typed = signal('');

  /** The places matching the current search. */
  protected readonly results = signal<PlaceSummaryDto[]>([]);

  /** The last search the backend answered, or `undefined` when the input is too short to search. */
  protected readonly searched = signal<string | undefined>(undefined);

  /** The GeoNames matches for the current search, or `undefined` until GeoNames is searched. */
  protected readonly geoResults = signal<GeoNamesPlaceDto[] | undefined>(undefined);

  /** Whether a GeoNames search or import is in flight. */
  protected readonly geoBusy = signal(false);

  /** Why GeoNames couldn't answer, such as it not being set up, or `undefined`. */
  protected readonly geoError = signal<string | undefined>(undefined);

  /** Whether the dropdown under the search input is showing. */
  protected readonly open = signal(false);

  /** Whether the new-place panel is open. */
  protected readonly creating = signal(false);

  /** Whether the new place is being saved. */
  protected readonly saving = signal(false);

  /** Why the new place couldn't be saved, or `undefined`. */
  protected readonly createError = signal<string | undefined>(undefined);

  /** The new place's fields. Kept apart from the surrounding form, so it doesn't affect that form's validity. */
  protected readonly newPlace = new FormGroup({
    name: new FormControl('', {
      nonNullable: true,
      validators: [notBlankValidator, Validators.maxLength(PLACE_NAME_MAX_LENGTH)],
    }),
    type: new FormControl<PlaceType | null>(null, Validators.required),
    parent: new FormControl<PlaceChoice | null>(null),
  });

  /** Whether the form has disabled this control. */
  protected readonly disabled = signal(false);

  /** Search text as it's typed; `switchMap` drops the answer to an older search when a newer one starts. */
  private readonly queries = new Subject<string>();

  private onChange: (value: PlaceChoice | null) => void = () => {};
  private onTouched: () => void = () => {};

  constructor() {
    this.queries
      .pipe(
        switchMap((query) =>
          query.length < MIN_QUERY_LENGTH
            ? of({ query: undefined, places: [] })
            : this.api.list(query).pipe(
                catchError(() => of([])),
                map((places) => ({ query, places })),
              ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe(({ query, places }) => {
        this.searched.set(query);
        this.results.set(places);
      });
  }

  /**
   * Searches for places as the user types, and keeps the text as the value unless typed text isn't allowed.
   *
   * @param text the search input's text
   */
  protected search(text: string): void {
    const query = text.trim();
    this.typed.set(text);
    this.open.set(true);
    this.resetGeoNames();
    this.queries.next(query);

    if (this.allowTyped()) {
      this.onChange(query ? { text: query } : null);
    }
  }

  /**
   * Chooses a place from the results, or one just added.
   *
   * @param place the chosen place
   */
  protected choose(place: PlaceSummaryDto): void {
    this.selected.set(place);
    this.resetSearch();
    this.onChange({ id: place.id });
    this.onTouched();
  }

  /** Searches GeoNames for the current search text. */
  protected searchGeoNames(): void {
    const query = this.searched();

    if (!query) {
      return;
    }

    this.geoBusy.set(true);
    this.geoError.set(undefined);

    this.api.searchGeoNames(query).subscribe({
      next: (places) => {
        this.geoBusy.set(false);
        this.geoResults.set(places);
      },
      error: (error: unknown) => {
        this.geoBusy.set(false);
        this.geoError.set(problemMessage(error, "Couldn't search GeoNames."));
      },
    });
  }

  /**
   * Imports a GeoNames place, with its region and country, and chooses it.
   *
   * @param place the GeoNames match
   */
  protected importGeoNames(place: GeoNamesPlaceDto): void {
    this.geoBusy.set(true);
    this.geoError.set(undefined);

    this.api.importGeoNames(place.geonameId).subscribe({
      next: (imported) => {
        this.geoBusy.set(false);
        this.choose(toSummary(imported));
      },
      error: (error: unknown) => {
        this.geoBusy.set(false);
        this.geoError.set(problemMessage(error, "Couldn't import this place."));
      },
    });
  }

  /** Clears the chosen place, so the user can search again. */
  protected clear(): void {
    this.selected.set(undefined);
    this.typed.set('');
    this.onChange(null);
    this.onTouched();
  }

  /** Opens the new-place panel, with the search text as the name. */
  protected startCreating(): void {
    this.newPlace.reset({ name: this.typed().trim(), type: null, parent: null });
    this.createError.set(undefined);
    this.creating.set(true);
  }

  /** Closes the new-place panel without saving. */
  protected cancelCreating(): void {
    this.creating.set(false);
  }

  /** Saves the new place to the gazetteer and chooses it. */
  protected createPlace(): void {
    if (this.newPlace.invalid) {
      this.newPlace.markAllAsTouched();
      return;
    }

    const value = this.newPlace.getRawValue();
    const parentId = value.parent?.id;
    this.saving.set(true);
    this.createError.set(undefined);

    this.api
      .create({
        type: value.type!,
        primaryName: { name: value.name.trim() },
        alternateNames: [],
        parents: parentId ? [{ parentId }] : [],
      })
      .subscribe({
        next: (place) => {
          this.saving.set(false);
          this.creating.set(false);
          this.choose(toSummary(place));
        },
        error: (error: unknown) => {
          this.saving.set(false);
          this.createError.set(problemMessage(error, "Couldn't add this place."));
        },
      });
  }

  /** Shows the dropdown again when the user comes back to the search input. */
  protected reopen(): void {
    this.open.set(true);
  }

  /** Hides the dropdown, keeping what's in it for when the user comes back. */
  protected close(): void {
    this.open.set(false);
  }

  /**
   * Hides the dropdown when the user clicks anywhere outside this picker. The click's path is read rather
   * than its target, because the clicked button may already be gone from the page by now.
   *
   * @param event the click anywhere on the page
   */
  protected closeIfOutside(event: MouseEvent): void {
    if (!event.composedPath().includes(this.host.nativeElement)) {
      this.close();
    }
  }

  /** Tells the form the user has left the search input. */
  protected markTouched(): void {
    this.onTouched();
  }

  /**
   * Shows the form's value. A new place ID is looked up so its name can be shown.
   *
   * @param value the chosen place or typed text, or `null`
   */
  writeValue(value: PlaceChoice | null): void {
    if (!value) {
      this.selected.set(undefined);
      this.typed.set('');
      this.resetSearch();
      return;
    }

    if (value.text !== undefined) {
      this.selected.set(undefined);
      this.typed.set(value.text);
      return;
    }

    if (this.selected()?.id === value.id) {
      return;
    }

    this.api.get(value.id).subscribe((place) => this.selected.set(toSummary(place)));
  }

  /**
   * Registers the form's change callback.
   *
   * @param onChange called with the new value whenever the user picks, types, or clears a place
   */
  registerOnChange(onChange: (value: PlaceChoice | null) => void): void {
    this.onChange = onChange;
  }

  /**
   * Registers the form's touched callback.
   *
   * @param onTouched called when the user has interacted with the picker
   */
  registerOnTouched(onTouched: () => void): void {
    this.onTouched = onTouched;
  }

  /**
   * Enables or disables the picker.
   *
   * @param isDisabled whether the form has disabled this control
   */
  setDisabledState(isDisabled: boolean): void {
    this.disabled.set(isDisabled);
  }

  /** Forgets the search and closes the new-place panel. */
  private resetSearch(): void {
    this.results.set([]);
    this.searched.set(undefined);
    this.creating.set(false);
    this.resetGeoNames();
  }

  /** Forgets the GeoNames search, which belongs to the old search text. */
  private resetGeoNames(): void {
    this.geoResults.set(undefined);
    this.geoError.set(undefined);
  }
}

/**
 * Shortens a place's details to what the picker shows.
 *
 * @param place the place's details
 * @returns the summary
 */
function toSummary(place: PlaceDetailDto): PlaceSummaryDto {
  return { id: place.id, type: place.type, name: place.primaryName.name, formatted: place.formatted };
}
