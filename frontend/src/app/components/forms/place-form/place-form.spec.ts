import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { PlaceForm } from './place-form';
import { PlaceDetailDto, PlaceSummaryDto } from '../../../api/place.model';
import { choose, find, submit, textOf, typeInto } from '../../../testing/dom';

describe('PlaceForm', () => {
  const kyklades: PlaceSummaryDto = {
    id: 'kyklades',
    type: 'REGIONAL_UNIT',
    name: 'Kyklades',
    formatted: 'Kyklades, Southern Aegean, Greece',
  };
  const andros: PlaceDetailDto = {
    id: 'andros',
    type: 'ISLAND',
    primaryName: { name: 'Andros', language: 'el' },
    alternateNames: [{ name: 'Andro', language: 'it' }],
    parents: [{ parentId: 'kyklades', parentName: 'Kyklades, Southern Aegean, Greece', fromYear: 1833 }],
    formatted: 'Andros, Kyklades, Southern Aegean, Greece',
  };
  let fixture: ComponentFixture<PlaceForm>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PlaceForm],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(PlaceForm);
    await fixture.whenStable();
  });

  afterEach(() => {
    http.verify();
  });

  /**
   * Clicks a button the way a user would and lets the template update.
   *
   * @param selector a CSS selector for the button
   */
  async function click(selector: string): Promise<void> {
    find<HTMLButtonElement>(fixture, selector).click();
    await fixture.whenStable();
  }

  it('Posts a new place with its parent and other names', async () => {
    typeInto(fixture, '#place-name', ' Andros ');
    typeInto(fixture, '#place-language', 'el');
    choose(fixture, '#place-type', 'ISLAND');

    await click('#add-parent');
    typeInto(fixture, '#parent-0', 'kyk');
    http.expectOne((request) => request.params.get('q') === 'kyk').flush([kyklades]);
    await fixture.whenStable();
    await click('.dropdown__list button');
    typeInto(fixture, '#parent-from-0', '1833');

    await click('#add-name');
    typeInto(fixture, '#name-0', 'Andro');
    typeInto(fixture, '#name-language-0', 'it');
    submit(fixture);

    const request = http.expectOne('/api/v1/places');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      type: 'ISLAND',
      primaryName: { name: 'Andros', language: 'el' },
      parents: [{ parentId: 'kyklades', fromYear: 1833, toYear: undefined }],
      alternateNames: [{ name: 'Andro', language: 'it', fromYear: undefined, toYear: undefined }],
    });
  });

  it('Shows an error and sends nothing when the name is blank', async () => {
    typeInto(fixture, '#place-name', '   ');
    submit(fixture);
    await fixture.whenStable();

    expect(textOf(fixture)).toContain('Enter the name the place goes by today.');
    http.expectNone('/api/v1/places');
  });

  it('Shows an error and sends nothing when a parent row has no place', async () => {
    typeInto(fixture, '#place-name', 'Andros');
    await click('#add-parent');
    submit(fixture);
    await fixture.whenStable();

    expect(textOf(fixture)).toContain('Parent 1: choose a place');
    http.expectNone('/api/v1/places');
  });

  it('Loads a place to edit and puts the changes', async () => {
    fixture.componentRef.setInput('placeId', 'andros');
    await fixture.whenStable();
    http.expectOne('/api/v1/places/andros').flush(andros);
    await fixture.whenStable();
    // The parent row's picker looks up its place's name.
    http.expectOne('/api/v1/places/kyklades').flush({ ...andros, id: 'kyklades', formatted: kyklades.formatted });
    await fixture.whenStable();

    expect(find<HTMLInputElement>(fixture, '#place-name').value).toBe('Andros');
    expect(find<HTMLInputElement>(fixture, '#name-0').value).toBe('Andro');
    expect(textOf(fixture)).toContain('Kyklades, Southern Aegean, Greece');

    typeInto(fixture, '#name-0', 'Andro (Italian)');
    submit(fixture);

    const request = http.expectOne('/api/v1/places/andros');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body.alternateNames[0].name).toBe('Andro (Italian)');
    expect(request.request.body.parents).toEqual([{ parentId: 'kyklades', fromYear: 1833, toYear: undefined }]);
  });

  it('Emits the saved place and clears the form after adding', async () => {
    const saved: PlaceDetailDto[] = [];
    fixture.componentInstance.saved.subscribe((place) => saved.push(place));
    typeInto(fixture, '#place-name', 'Greece');
    submit(fixture);

    http.expectOne('/api/v1/places').flush({ ...andros, id: 'greece' });
    await fixture.whenStable();

    expect(saved.map((place) => place.id)).toEqual(['greece']);
    expect(find<HTMLInputElement>(fixture, '#place-name').value).toBe('');
  });

  it("Shows the backend's detail when it rejects the place", async () => {
    typeInto(fixture, '#place-name', 'Greece');
    submit(fixture);

    http
      .expectOne('/api/v1/places')
      .flush({ detail: 'Two parents of Greece cover the same years' }, { status: 400, statusText: 'Bad Request' });
    await fixture.whenStable();

    expect(textOf(fixture)).toContain('Two parents of Greece cover the same years');
  });
});
