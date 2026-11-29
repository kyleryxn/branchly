import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { SiteHeader } from './site-header';

describe('SiteHeader', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SiteHeader],
      providers: [provideRouter([])],
    }).compileComponents();
  });

  it('Links "Branchly" to the home page', async () => {
    const fixture = TestBed.createComponent(SiteHeader);
    await fixture.whenStable();

    const link = (fixture.nativeElement as HTMLElement).querySelector('a.site-header__brand');
    expect(link?.textContent?.trim()).toBe('Branchly');
    expect(link?.getAttribute('href')).toBe('/');
  });

  it('Links to the places page', async () => {
    const fixture = TestBed.createComponent(SiteHeader);
    await fixture.whenStable();

    const link = (fixture.nativeElement as HTMLElement).querySelector('nav a');
    expect(link?.textContent?.trim()).toBe('Places');
    expect(link?.getAttribute('href')).toBe('/places');
  });
});
