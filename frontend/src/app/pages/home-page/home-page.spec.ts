import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { HomePage } from './home-page';

describe('HomePage', () => {
  let fixture: ComponentFixture<HomePage>;
  let router: Router;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [HomePage],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigate').mockResolvedValue(true);
    fixture = TestBed.createComponent(HomePage);
    await fixture.whenStable();
  });

  /**
   * Types an ID into the form and submits it.
   *
   * @param value the text to type
   */
  function submit(value: string): void {
    const element = fixture.nativeElement as HTMLElement;
    element.querySelector('input')!.value = value;
    element.querySelector('form')!.dispatchEvent(new Event('submit'));
  }

  it('Opens the tree with surrounding spaces trimmed from the ID', () => {
    submit('  tree-1  ');

    expect(router.navigate).toHaveBeenCalledWith(['/trees', 'tree-1']);
  });

  it('Stays on the page when the ID is blank', () => {
    submit('   ');

    expect(router.navigate).not.toHaveBeenCalled();
  });
});
