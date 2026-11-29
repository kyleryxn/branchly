import { Component, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { PageHeader } from '../../components/page-header/page-header';
import { PlaceForm } from '../../components/forms/place-form/place-form';
import { PlacesApi } from '../../api/places.api';
import { PLACE_TYPES, PlaceType } from '../../api/place.model';

/** The page at `/places`: every place in the gazetteer, and a form to add or edit one. */
@Component({
  imports: [PageHeader, PlaceForm],
  selector: 'app-places-page',
  styleUrl: './places-page.scss',
  templateUrl: './places-page.html',
})
export class PlacesPage {
  private readonly api = inject(PlacesApi);

  /** Every place, sorted by how it reads today. */
  protected readonly places = rxResource({
    stream: () => this.api.list(),
  });

  /** The place being edited, or `undefined` while adding a new one. */
  protected readonly editing = signal<string | undefined>(undefined);

  /**
   * Gets the label shown for a place type.
   *
   * @param type the type
   * @returns its label, such as "Regional unit"
   */
  protected typeLabel(type: PlaceType): string {
    return PLACE_TYPES.find((option) => option.value === type)?.label ?? type;
  }

  /**
   * Opens a place in the form.
   *
   * @param placeId the place to edit
   */
  protected edit(placeId: string): void {
    this.editing.set(placeId);
  }

  /** Switches the form back to adding a new place. */
  protected stopEditing(): void {
    this.editing.set(undefined);
  }

  /** Reloads the list after a save, so it shows the change, and goes back to adding. */
  protected onSaved(): void {
    this.places.reload();
    this.editing.set(undefined);
  }
}
