import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { PlacePicker } from './place-picker';
import { PlaceChoice, PlaceDetailDto, PlaceSummaryDto } from '../../api/place.model';
import { chooseByText, find, textOf, typeInto } from '../../testing/dom';

/** A form control bound to a picker, the way a real form uses it. */
@Component({
  imports: [ReactiveFormsModule, PlacePicker],
  template: `<app-place-picker [formControl]="control" inputId="place" label="Birth place" />`,
})
class Host {
  readonly control = new FormControl<PlaceChoice | null>(null);
}

describe('PlacePicker', () => {
  const andros: PlaceSummaryDto = {
    id: 'andros',
    type: 'ISLAND',
    name: 'Andros',
    formatted: 'Andros, Kyklades, Southern Aegean, Greece',
  };
  let fixture: ComponentFixture<Host>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Host],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(Host);
    await fixture.whenStable();
  });

  afterEach(() => {
    http.verify();
  });

  /**
   * Finds a button by its text.
   *
   * @param text the button's text
   * @returns the button
   */
  function findButton(text: string): HTMLButtonElement {
    const button = Array.from(fixture.nativeElement.querySelectorAll('button') as NodeListOf<HTMLButtonElement>)
      .find((candidate) => candidate.textContent?.trim() === text);
    if (!button) {
      throw new Error(`No button "${text}"`);
    }
    return button;
  }

  /**
   * Types a search and answers it with the given places.
   *
   * @param query the text to type
   * @param places the backend's answer
   */
  async function searchFor(query: string, places: PlaceSummaryDto[]): Promise<void> {
    typeInto(fixture, '#place', query);
    http.expectOne((request) => request.url === '/api/v1/places' && request.params.get('q') === query).flush(places);
    await fixture.whenStable();
  }

  it('Shows the places that match the search', async () => {
    await searchFor('and', [andros]);

    expect(textOf(fixture)).toContain('Andros, Kyklades, Southern Aegean, Greece');
  });

  it('Keeps the typed text as the value when no place is chosen', async () => {
    await searchFor('Menites', []);

    expect(fixture.componentInstance.control.value).toEqual({ text: 'Menites' });
    expect(find(fixture, '.dropdown__note').textContent).toContain('saved as typed');
  });

  it('Adds a new place inside a chosen parent and chooses it', async () => {
    await searchFor('Menites', []);
    find<HTMLButtonElement>(fixture, '.place-picker__add').click();
    await fixture.whenStable();

    expect(find<HTMLInputElement>(fixture, '#place-new-name').value).toBe('Menites');
    chooseByText(fixture, '#place-new-type', 'Village');
    typeInto(fixture, '#place-new-parent', 'and');
    http.expectOne((request) => request.url === '/api/v1/places' && request.params.get('q') === 'and').flush([andros]);
    await fixture.whenStable();
    find<HTMLButtonElement>(fixture, '.place-picker__new .dropdown__list button').click();
    await fixture.whenStable();
    findButton('Add place').click();

    const request = http.expectOne((r) => r.url === '/api/v1/places' && r.method === 'POST');
    expect(request.request.body).toEqual({
      type: 'VILLAGE',
      primaryName: { name: 'Menites' },
      alternateNames: [],
      parents: [{ parentId: 'andros' }],
    });
    request.flush({
      id: 'menites',
      type: 'VILLAGE',
      primaryName: { name: 'Menites' },
      alternateNames: [],
      parents: [],
      formatted: 'Menites, Andros, Kyklades, Southern Aegean, Greece',
    } satisfies PlaceDetailDto);
    await fixture.whenStable();

    expect(fixture.componentInstance.control.value).toEqual({ id: 'menites' });
    expect(find(fixture, '.place-picker__name').textContent).toBe('Menites, Andros, Kyklades, Southern Aegean, Greece');
  });

  it('Does not add a place without a type', async () => {
    await searchFor('Menites', []);
    find<HTMLButtonElement>(fixture, '.place-picker__add').click();
    await fixture.whenStable();

    findButton('Add place').click();
    await fixture.whenStable();

    http.expectNone((r) => r.method === 'POST');
    expect(textOf(fixture)).toContain("Enter the place's name and choose its type.");
  });

  it('Searches GeoNames and imports the chosen match', async () => {
    await searchFor('Menites', []);
    find<HTMLButtonElement>(fixture, '.place-picker__geonames').click();
    http
      .expectOne((r) => r.url === '/api/v1/places/geonames' && r.params.get('q') === 'Menites')
      .flush([{ geonameId: 263000, name: 'Menites', type: 'VILLAGE', formatted: 'Menites, South Aegean, Greece' }]);
    await fixture.whenStable();

    find<HTMLButtonElement>(fixture, '.dropdown__list button').click();
    http.expectOne((r) => r.url === '/api/v1/places/geonames/263000' && r.method === 'POST').flush({
      id: 'menites',
      type: 'VILLAGE',
      primaryName: { name: 'Menites' },
      alternateNames: [],
      parents: [],
      formatted: 'Menites, Andros, South Aegean, Greece',
      geonameId: 263000,
    } satisfies PlaceDetailDto);
    await fixture.whenStable();

    expect(fixture.componentInstance.control.value).toEqual({ id: 'menites' });
    expect(find(fixture, '.place-picker__name').textContent).toBe('Menites, Andros, South Aegean, Greece');
  });

  it("Shows why GeoNames couldn't be searched", async () => {
    await searchFor('Menites', []);
    find<HTMLButtonElement>(fixture, '.place-picker__geonames').click();
    http
      .expectOne((r) => r.url === '/api/v1/places/geonames')
      .flush({ detail: "GeoNames isn't set up." }, { status: 503, statusText: 'Service Unavailable' });
    await fixture.whenStable();

    expect(textOf(fixture)).toContain("GeoNames isn't set up.");
    expect(fixture.componentInstance.control.value).toEqual({ text: 'Menites' });
  });

  it('Hides the matches when the user clicks outside the picker, and shows them again on focus', async () => {
    await searchFor('and', [andros]);

    document.body.click();
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelector('.dropdown')).toBeNull();

    find<HTMLInputElement>(fixture, '#place').dispatchEvent(new Event('focus'));
    await fixture.whenStable();
    expect(textOf(fixture)).toContain('Andros, Kyklades, Southern Aegean, Greece');
  });

  it('Hides the matches on Escape but keeps the typed text', async () => {
    await searchFor('Menites', []);

    find<HTMLInputElement>(fixture, '#place').dispatchEvent(
      new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }),
    );
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelector('.dropdown')).toBeNull();
    expect(fixture.componentInstance.control.value).toEqual({ text: 'Menites' });
  });

  it('Does not search for a single letter', () => {
    typeInto(fixture, '#place', 'a');

    http.expectNone('/api/v1/places');
  });

  it("Sets the control to the chosen place's ID and shows its name", async () => {
    await searchFor('and', [andros]);

    find<HTMLButtonElement>(fixture, '.dropdown__list button').click();
    await fixture.whenStable();

    expect(fixture.componentInstance.control.value).toEqual({ id: 'andros' });
    expect(find(fixture, '.place-picker__name').textContent).toBe('Andros, Kyklades, Southern Aegean, Greece');
  });

  it('Clears the control when Change is clicked', async () => {
    await searchFor('and', [andros]);
    find<HTMLButtonElement>(fixture, '.dropdown__list button').click();
    await fixture.whenStable();

    find<HTMLButtonElement>(fixture, '.place-picker__chosen button').click();
    await fixture.whenStable();

    expect(fixture.componentInstance.control.value).toBeNull();
    expect(find(fixture, '#place')).toBeTruthy();
  });

  it('Looks up the name of a place set by the form', async () => {
    fixture.componentInstance.control.setValue({ id: 'andros' });
    const detail: PlaceDetailDto = {
      id: 'andros',
      type: 'ISLAND',
      primaryName: { name: 'Andros', language: 'el' },
      alternateNames: [],
      parents: [],
      formatted: 'Andros, Kyklades, Southern Aegean, Greece',
    };
    http.expectOne('/api/v1/places/andros').flush(detail);
    await fixture.whenStable();

    expect(find(fixture, '.place-picker__name').textContent).toBe('Andros, Kyklades, Southern Aegean, Greece');
  });
});
