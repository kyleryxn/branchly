import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { PlacesPage } from './places-page';
import { PlaceSummaryDto } from '../../api/place.model';
import { find, textOf } from '../../testing/dom';

describe('PlacesPage', () => {
  const places: PlaceSummaryDto[] = [
    { id: 'andros', type: 'ISLAND', name: 'Andros', formatted: 'Andros, Kyklades, Southern Aegean, Greece' },
    { id: 'greece', type: 'COUNTRY', name: 'Greece', formatted: 'Greece' },
  ];
  let fixture: ComponentFixture<PlacesPage>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PlacesPage],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(PlacesPage);
    fixture.detectChanges();
  });

  afterEach(() => {
    http.verify();
  });

  it('Lists every place with its type', async () => {
    http.expectOne('/api/v1/places').flush(places);
    await fixture.whenStable();

    const rows = (fixture.nativeElement as HTMLElement).querySelectorAll('.places li');
    expect(rows.length).toBe(2);
    expect(rows[0].textContent).toContain('Andros, Kyklades, Southern Aegean, Greece');
    expect(rows[0].textContent).toContain('Island');
  });

  it('Shows how to start when there are no places', async () => {
    http.expectOne('/api/v1/places').flush([]);
    await fixture.whenStable();

    expect(textOf(fixture)).toContain('No places yet.');
  });

  it('Opens a place in the form when Edit is clicked', async () => {
    http.expectOne('/api/v1/places').flush(places);
    await fixture.whenStable();

    find<HTMLButtonElement>(fixture, '.places li button').click();
    await fixture.whenStable();

    http.expectOne('/api/v1/places/andros');
    expect(textOf(fixture)).toContain('Edit place');
  });
});
