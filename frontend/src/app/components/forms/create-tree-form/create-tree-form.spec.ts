import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { CreateTreeForm } from './create-tree-form';
import { submit, textOf, typeInto } from '../../../testing/dom';

describe('CreateTreeForm', () => {
  const url = '/api/v1/trees';
  let fixture: ComponentFixture<CreateTreeForm>;
  let http: HttpTestingController;
  let router: Router;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CreateTreeForm],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    http = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigate').mockResolvedValue(true);
    fixture = TestBed.createComponent(CreateTreeForm);
    await fixture.whenStable();
  });

  afterEach(() => {
    http.verify();
  });

  it('Posts the trimmed name and leaves out a blank description', () => {
    typeInto(fixture, '#tree-name', '  My Family ');
    submit(fixture);

    const request = http.expectOne(url);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ name: 'My Family', description: undefined });
  });

  it('Opens the new tree when the backend accepts it', async () => {
    typeInto(fixture, '#tree-name', 'My Family');
    submit(fixture);
    http
      .expectOne(url)
      .flush({ id: 'tree-9', name: 'My Family', createdAt: '2026-11-23T10:00:00Z' }, { status: 201, statusText: 'Created' });
    await fixture.whenStable();

    expect(router.navigate).toHaveBeenCalledWith(['/trees', 'tree-9']);
  });

  it('Shows an error and sends nothing when the name is only spaces', async () => {
    typeInto(fixture, '#tree-name', '   ');
    submit(fixture);
    await fixture.whenStable();

    http.expectNone(url);
    expect(textOf(fixture)).toContain('Enter a name for the tree.');
  });

  it('Reports the backend as unreachable when the proxy returns 502', async () => {
    typeInto(fixture, '#tree-name', 'My Family');
    submit(fixture);
    http.expectOne(url).flush(null, { status: 502, statusText: 'Bad Gateway' });
    await fixture.whenStable();

    expect(textOf(fixture)).toContain("Couldn't reach the server.");
  });
});
