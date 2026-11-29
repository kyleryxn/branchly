import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { PageHeader } from './page-header';

/** Hosts a page header with projected content, as a page would use it. */
@Component({
  imports: [PageHeader],
  template: `<app-page-header heading="People"><p class="extra">Extra</p></app-page-header>`,
})
class HostWithContent {}

describe('PageHeader', () => {
  let fixture: ComponentFixture<PageHeader>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PageHeader, HostWithContent],
      providers: [provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(PageHeader);
    fixture.componentRef.setInput('heading', 'People');
  });

  /**
   * Returns the rendered header element.
   *
   * @returns the component's host element
   */
  function element(): HTMLElement {
    return fixture.nativeElement as HTMLElement;
  }

  it('Renders the heading as the h1', async () => {
    await fixture.whenStable();

    expect(element().querySelector('h1')?.textContent).toBe('People');
  });

  it('Shows no back link when none is given', async () => {
    await fixture.whenStable();

    expect(element().querySelector('a')).toBeNull();
  });

  it('Shows the back link with its label when one is given', async () => {
    fixture.componentRef.setInput('backLink', '/');
    fixture.componentRef.setInput('backLabel', 'Open another tree');
    await fixture.whenStable();

    const link = element().querySelector('a');
    expect(link?.getAttribute('href')).toBe('/');
    expect(link?.textContent).toBe('Open another tree');
  });

  it('Renders projected content under the heading', async () => {
    const host = TestBed.createComponent(HostWithContent);
    await host.whenStable();

    const extra = (host.nativeElement as HTMLElement).querySelector('app-page-header .extra');
    expect(extra?.textContent).toBe('Extra');
  });
});
