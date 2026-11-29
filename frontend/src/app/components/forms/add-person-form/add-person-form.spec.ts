import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { AddPersonForm } from './add-person-form';
import { PersonDto } from '../../../api/tree-graph.model';
import { choose, chooseByText, find, submit, textOf, typeInto } from '../../../testing/dom';

describe('AddPersonForm', () => {
  const url = '/api/v1/trees/tree-1/people';
  let fixture: ComponentFixture<AddPersonForm>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AddPersonForm],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(AddPersonForm);
    fixture.componentRef.setInput('treeId', 'tree-1');
    await fixture.whenStable();
  });

  afterEach(() => {
    http.verify();
  });

  it('Posts the trimmed names and sex, leaving out unknown fields', () => {
    typeInto(fixture, '#given-name', '  Alex ');
    typeInto(fixture, '#surname', 'Example');
    choose(fixture, '#sex', 'FEMALE');
    submit(fixture);

    const request = http.expectOne(url);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      givenName: 'Alex',
      surname: 'Example',
      sex: 'FEMALE',
      birthDate: undefined,
      birthPlaceId: undefined,
      birthPlaceText: undefined,
      birthPlaceRecorded: undefined,
      deathDate: undefined,
      deathPlaceId: undefined,
      deathPlaceText: undefined,
      deathPlaceRecorded: undefined,
    });
  });

  it('Posts the ID of the chosen birth place', async () => {
    typeInto(fixture, '#given-name', 'Nikolaos');
    typeInto(fixture, '#birth-place', 'men');
    http
      .expectOne((request) => request.url === '/api/v1/places')
      .flush([{ id: 'menites', type: 'VILLAGE', name: 'Menites', formatted: 'Menites, Andros, Greece' }]);
    await fixture.whenStable();
    find<HTMLButtonElement>(fixture, '.dropdown__list button').click();
    submit(fixture);

    const body = http.expectOne(url).request.body;
    expect(body.birthPlaceId).toBe('menites');
    expect(body.birthPlaceText).toBeUndefined();
    expect(body.deathPlaceId).toBeUndefined();
  });

  it('Posts the typed birth place when no place is chosen', async () => {
    typeInto(fixture, '#given-name', 'Nikolaos');
    typeInto(fixture, '#birth-place', ' Menites, Andros ');
    http.expectOne((request) => request.url === '/api/v1/places').flush([]);
    await fixture.whenStable();
    submit(fixture);

    const body = http.expectOne(url).request.body;
    expect(body.birthPlaceText).toBe('Menites, Andros');
    expect(body.birthPlaceId).toBeUndefined();
  });

  it('Posts the birth place as recorded, trimmed', () => {
    typeInto(fixture, '#given-name', 'Nikolaos');
    typeInto(fixture, '#birth-place-recorded', ' Menites, Ottoman Empire ');
    submit(fixture);

    const body = http.expectOne(url).request.body;
    expect(body.birthPlaceRecorded).toBe('Menites, Ottoman Empire');
    expect(body.birthPlaceId).toBeUndefined();
  });

  it('Posts a birth date with only the parts that were entered', () => {
    typeInto(fixture, '#surname', 'Example');
    chooseByText(fixture, '#birth-month', 'February');
    typeInto(fixture, '#birth-year', '1900');
    submit(fixture);

    expect(http.expectOne(url).request.body.birthDate).toEqual({ year: 1900, month: 2 });
  });

  it('Shows an error and sends nothing when both names are blank', async () => {
    submit(fixture);
    await fixture.whenStable();

    http.expectNone(url);
    expect(textOf(fixture)).toContain('Enter a given name, a surname, or both.');
  });

  it('Shows an error and sends nothing when a month is entered without a year', async () => {
    typeInto(fixture, '#given-name', 'Alex');
    chooseByText(fixture, '#birth-month', 'February');
    submit(fixture);
    await fixture.whenStable();

    http.expectNone(url);
    expect(textOf(fixture)).toContain('Birth date: a day needs a month');
  });

  it('Emits the saved person and clears the form when the backend accepts it', async () => {
    const saved: PersonDto = { id: 'p1', givenName: 'Alex', sex: 'UNKNOWN' };
    let emitted: PersonDto | undefined;
    fixture.componentInstance.created.subscribe((person) => (emitted = person));

    typeInto(fixture, '#given-name', 'Alex');
    submit(fixture);
    http.expectOne(url).flush(saved, { status: 201, statusText: 'Created' });
    await fixture.whenStable();

    expect(emitted).toEqual(saved);
    expect(find<HTMLInputElement>(fixture, '#given-name').value).toBe('');
  });

  it("Shows the backend's detail when it rejects the person", async () => {
    typeInto(fixture, '#given-name', 'Alex');
    chooseByText(fixture, '#birth-day', '30');
    chooseByText(fixture, '#birth-month', 'February');
    typeInto(fixture, '#birth-year', '1900');
    submit(fixture);
    http
      .expectOne(url)
      .flush({ detail: 'Invalid date: FEBRUARY 30' }, { status: 400, statusText: 'Bad Request' });
    await fixture.whenStable();

    expect(textOf(fixture)).toContain('Invalid date: FEBRUARY 30');
  });

  it('Disables the button while the save is in flight', async () => {
    typeInto(fixture, '#given-name', 'Alex');
    submit(fixture);
    await fixture.whenStable();

    expect(find<HTMLButtonElement>(fixture, 'button').disabled).toBe(true);
    http.expectOne(url);
  });
});
