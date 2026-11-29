import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { RecordedPlaceInput } from './recorded-place-input';
import { find, textOf, typeInto } from '../../testing/dom';

/** A form control bound to the field, the way a real form uses it. */
@Component({
  imports: [ReactiveFormsModule, RecordedPlaceInput],
  template: `<app-recorded-place-input [formControl]="control" inputId="recorded" />`,
})
class Host {
  readonly control = new FormControl('', { nonNullable: true });
}

describe('RecordedPlaceInput', () => {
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
   * Types text, opens a GeoNames search, and answers it.
   *
   * @param text the text to type
   * @param body the backend's answer
   * @param status the answer's HTTP status
   */
  async function searchGeoNames(text: string, body: object, status = 200): Promise<void> {
    typeInto(fixture, '#recorded', text);
    await fixture.whenStable();
    find<HTMLButtonElement>(fixture, '.recorded-place__geonames').click();
    http
      .expectOne((r) => r.url === '/api/v1/places/geonames' && r.params.get('historical') === 'true')
      .flush(body, { status, statusText: status === 200 ? 'OK' : 'Service Unavailable' });
    await fixture.whenStable();
  }

  it('Keeps the typed text as the value without searching', async () => {
    typeInto(fixture, '#recorded', 'Menites, Ottoman Empire');
    await fixture.whenStable();

    expect(fixture.componentInstance.control.value).toBe('Menites, Ottoman Empire');
    http.expectNone('/api/v1/places/geonames');
  });

  it("Fills the field with a historical match's name when it's chosen", async () => {
    await searchGeoNames('ottoman', [
      { geonameId: 298795, name: 'Ottoman Empire', type: 'COUNTRY', formatted: 'Ottoman Empire' },
    ]);

    find<HTMLButtonElement>(fixture, '.dropdown__list button').click();
    await fixture.whenStable();

    expect(fixture.componentInstance.control.value).toBe('Ottoman Empire');
    expect(find<HTMLInputElement>(fixture, '#recorded').value).toBe('Ottoman Empire');
    expect(fixture.nativeElement.querySelector('.dropdown')).toBeNull();
  });

  it('Shows a place found by an old name with where it is now, and fills in only the old name', async () => {
    await searchGeoNames('Erzsébetváros', [
      {
        geonameId: 669135,
        name: 'Dumbrăveni',
        type: 'TOWN',
        formatted: 'Dumbrăveni, Sibiu, Romania',
        matchedName: 'Erzsébetváros',
      },
    ]);

    expect(find(fixture, '.recorded-place__now').textContent).toBe('(now Dumbrăveni, Sibiu, Romania)');
    find<HTMLButtonElement>(fixture, '.dropdown__list button').click();
    await fixture.whenStable();

    expect(fixture.componentInstance.control.value).toBe('Erzsébetváros');
  });

  it('Shows no present-day hint for a place found by its own name', async () => {
    await searchGeoNames('ottoman', [
      { geonameId: 298795, name: 'Ottoman Empire', type: 'COUNTRY', formatted: 'Ottoman Empire' },
    ]);

    expect(fixture.nativeElement.querySelector('.recorded-place__now')).toBeNull();
  });

  it('Says when GeoNames has no match and keeps the text', async () => {
    await searchGeoNames('Menites', []);

    expect(find(fixture, '.dropdown__note').textContent).toContain('no place that was ever called “Menites”');
    expect(fixture.componentInstance.control.value).toBe('Menites');
  });

  it("Shows why GeoNames couldn't be searched", async () => {
    await searchGeoNames('ottoman', { detail: "GeoNames isn't set up." }, 503);

    expect(textOf(fixture)).toContain("GeoNames isn't set up.");
  });

  it('Hides the dropdown when the user clicks outside the field', async () => {
    typeInto(fixture, '#recorded', 'ottoman');
    await fixture.whenStable();

    document.body.click();
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelector('.dropdown')).toBeNull();
  });
});
