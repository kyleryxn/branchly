import { ComponentFixture } from '@angular/core/testing';

/**
 * Finds an element in a fixture's rendered DOM, failing the test if it's missing.
 *
 * @param fixture the component fixture
 * @param selector a CSS selector
 * @returns the first matching element
 */
export function find<T extends Element = HTMLElement>(fixture: ComponentFixture<unknown>, selector: string): T {
  const element = (fixture.nativeElement as HTMLElement).querySelector<T>(selector);
  if (element === null) {
    throw new Error(`No element matches ${selector}`);
  }

  return element;
}

/**
 * Types into a text, number, or textarea input the way a user would, so the form control updates.
 *
 * @param fixture the component fixture
 * @param selector a CSS selector for the input
 * @param value the text to type
 */
export function typeInto(fixture: ComponentFixture<unknown>, selector: string, value: string): void {
  const input = find<HTMLInputElement | HTMLTextAreaElement>(fixture, selector);
  input.value = value;
  input.dispatchEvent(new Event('input'));
}

/**
 * Picks an option in a select the way a user would.
 *
 * @param fixture the component fixture
 * @param selector a CSS selector for the select
 * @param value the option's value
 */
export function choose(fixture: ComponentFixture<unknown>, selector: string, value: string): void {
  const select = find<HTMLSelectElement>(fixture, selector);
  select.value = value;
  select.dispatchEvent(new Event('change'));
}

/**
 * Submits a form the way pressing its submit button would.
 *
 * @param fixture the component fixture
 * @param selector a CSS selector for the form; defaults to the first form
 */
export function submit(fixture: ComponentFixture<unknown>, selector = 'form'): void {
  find<HTMLFormElement>(fixture, selector).dispatchEvent(new Event('submit'));
}

/**
 * Returns the fixture's visible text.
 *
 * @param fixture the component fixture
 * @returns the rendered text content
 */
export function textOf(fixture: ComponentFixture<unknown>): string {
  return (fixture.nativeElement as HTMLElement).textContent ?? '';
}

/**
 * Picks the option whose visible text matches, the way a user would; works with `[ngValue]` options.
 *
 * @param fixture the component fixture
 * @param selector a CSS selector for the select
 * @param text the option's visible text
 */
export function chooseByText(fixture: ComponentFixture<unknown>, selector: string, text: string): void {
  const select = find<HTMLSelectElement>(fixture, selector);
  const index = Array.from(select.options).findIndex(option => option.text.trim() === text);
  if (index === -1) {
    throw new Error(`No option "${text}" in ${selector}`);
  }

  select.selectedIndex = index;
  select.dispatchEvent(new Event('change'));
}
