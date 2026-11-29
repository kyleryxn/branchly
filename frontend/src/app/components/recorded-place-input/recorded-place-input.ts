import { Component, ElementRef, forwardRef, inject, input, signal } from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';
import { PlacesApi } from '../../api/places.api';
import { GeoNamesPlaceDto } from '../../api/place.model';
import { problemMessage } from '../../shared/problem-message';

/** The fewest characters worth searching GeoNames for. */
const MIN_QUERY_LENGTH = 2;

/**
 * A text field for a place as it was recorded at the time, such as "Menites, Ottoman Empire", that can look
 * places up in GeoNames by any of their names, old or current, including former places. Choosing a match
 * fills the field with the old name alone when it matched one, since today's region and country wouldn't
 * fit it, and otherwise with the place in full. The text can still be edited; nothing is imported. Works as a form control whose value is the text:
 * `<app-recorded-place-input formControlName="birthPlaceRecorded" inputId="birth-place-recorded" />`.
 */
@Component({
  selector: 'app-recorded-place-input',
  styleUrl: './recorded-place-input.scss',
  templateUrl: './recorded-place-input.html',
  providers: [{ provide: NG_VALUE_ACCESSOR, useExisting: forwardRef(() => RecordedPlaceInput), multi: true }],
  host: { '(document:click)': 'closeIfOutside($event)' },
})
export class RecordedPlaceInput implements ControlValueAccessor {
  private readonly api = inject(PlacesApi);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);

  /** The input's ID, so a page can have several. */
  readonly inputId = input.required<string>();

  /** The text shown on the input. */
  readonly label = input('Historical place (as recorded)');

  /** The field's text. */
  protected readonly text = signal('');

  /** Whether the dropdown under the input is showing. */
  protected readonly open = signal(false);

  /** The GeoNames matches for the current text, or `undefined` until GeoNames is searched. */
  protected readonly results = signal<GeoNamesPlaceDto[] | undefined>(undefined);

  /** Whether a GeoNames search is in flight. */
  protected readonly busy = signal(false);

  /** Why GeoNames couldn't answer, or `undefined`. */
  protected readonly error = signal<string | undefined>(undefined);

  /** Whether the form has disabled this control. */
  protected readonly disabled = signal(false);

  private onChange: (value: string) => void = () => {};
  private onTouched: () => void = () => {};

  /** {@return the trimmed text, if it's long enough to search for, otherwise `undefined`} */
  protected query(): string | undefined {
    const query = this.text().trim();
    return query.length >= MIN_QUERY_LENGTH ? query : undefined;
  }

  /**
   * Keeps the typed text as the value, and forgets the last search, which was for older text.
   *
   * @param text the input's text
   */
  protected type(text: string): void {
    this.text.set(text);
    this.results.set(undefined);
    this.error.set(undefined);
    this.open.set(true);
    this.onChange(text);
  }

  /** Searches GeoNames for places that have ever had the current text as a name. */
  protected searchGeoNames(): void {
    const query = this.query();

    if (!query) {
      return;
    }

    this.busy.set(true);
    this.error.set(undefined);

    this.api.searchGeoNames(query, true).subscribe({
      next: (places) => {
        this.busy.set(false);
        this.results.set(places);
      },
      error: (error: unknown) => {
        this.busy.set(false);
        this.error.set(problemMessage(error, "Couldn't search GeoNames."));
      },
    });
  }

  /**
   * Fills the field with a match and closes the dropdown: just the old name it was found by, such as
   * "Erzsébetváros", or the whole present-day place when it was found by its own name.
   *
   * @param place the GeoNames match
   */
  protected choose(place: GeoNamesPlaceDto): void {
    const text = place.matchedName ?? place.formatted;
    this.text.set(text);
    this.results.set(undefined);
    this.open.set(false);
    this.onChange(text);
    this.onTouched();
  }

  /** Shows the dropdown again when the user comes back to the input. */
  protected reopen(): void {
    this.open.set(true);
  }

  /** Hides the dropdown, keeping its results for when the user comes back. */
  protected close(): void {
    this.open.set(false);
  }

  /**
   * Hides the dropdown when the user clicks anywhere outside this field. The click's path is read rather
   * than its target, because the clicked button may already be gone from the page by now.
   *
   * @param event the click anywhere on the page
   */
  protected closeIfOutside(event: MouseEvent): void {
    if (!event.composedPath().includes(this.host.nativeElement)) {
      this.close();
    }
  }

  /** Tells the form the user has left the input. */
  protected markTouched(): void {
    this.onTouched();
  }

  /**
   * Shows the form's value.
   *
   * @param value the text, or `null` when the form is reset
   */
  writeValue(value: string | null): void {
    this.text.set(value ?? '');
    this.results.set(undefined);
    this.error.set(undefined);
    this.open.set(false);
  }

  /**
   * Registers the form's change callback.
   *
   * @param onChange called with the new text whenever the user types or chooses a match
   */
  registerOnChange(onChange: (value: string) => void): void {
    this.onChange = onChange;
  }

  /**
   * Registers the form's touched callback.
   *
   * @param onTouched called when the user has left the input or chosen a match
   */
  registerOnTouched(onTouched: () => void): void {
    this.onTouched = onTouched;
  }

  /**
   * Enables or disables the field.
   *
   * @param isDisabled whether the form has disabled this control
   */
  setDisabledState(isDisabled: boolean): void {
    this.disabled.set(isDisabled);
  }
}
