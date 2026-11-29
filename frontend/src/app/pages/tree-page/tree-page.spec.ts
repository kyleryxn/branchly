import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { TreePage } from './tree-page';
import { By } from '@angular/platform-browser';
import { TreeGraphDto } from '../../api/tree-graph.model';
import { AddPersonForm } from '../../components/forms/add-person-form/add-person-form';
import { LinkPeopleForm } from '../../components/forms/link-people-form/link-people-form';

describe('TreePage', () => {
  let fixture: ComponentFixture<TreePage>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TreePage],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(TreePage);
    fixture.componentRef.setInput('treeId', 'tree-1');
    fixture.detectChanges();
  });

  afterEach(() => {
    http.verify();
  });

  /**
   * Returns the page's visible text.
   *
   * @returns the text content of the rendered component
   */
  function text(): string {
    return (fixture.nativeElement as HTMLElement).textContent ?? '';
  }

  it('Shows a loading message while the request is pending', () => {
    http.expectOne('/api/v1/trees/tree-1/graph');

    expect(text()).toContain('Loading');
  });

  it('Lists each person when the tree has people', async () => {
    const graph: TreeGraphDto = {
      people: [
        { id: 'p1', givenName: 'Alex', surname: 'Example', sex: 'UNKNOWN', birthDate: { year: 1990 } },
        { id: 'p2', sex: 'FEMALE' },
      ],
      relationships: [],
    };

    http.expectOne('/api/v1/trees/tree-1/graph').flush(graph);
    await fixture.whenStable();

    const rows = (fixture.nativeElement as HTMLElement).querySelectorAll('.people li');
    expect(rows.length).toBe(2);
    expect(rows[0].textContent).toContain('Alex Example');
    expect(rows[0].textContent).toContain('b. 1990');
    expect(rows[1].textContent).toContain('Unknown name');
  });

  it('Shows where a person was born and died under their name', async () => {
    const graph: TreeGraphDto = {
      people: [
        {
          id: 'p1',
          givenName: 'Nikolaos',
          sex: 'MALE',
          birthPlace: { id: 'menites', current: 'Menites, Andros, Greece', historical: 'Menites, Andros, Ottoman Empire' },
          deathPlace: { id: 'andros', current: 'Andros, Greece' },
        },
      ],
      relationships: [],
    };

    http.expectOne('/api/v1/trees/tree-1/graph').flush(graph);
    await fixture.whenStable();

    const lines = Array.from((fixture.nativeElement as HTMLElement).querySelectorAll('.people li .places'));
    expect(lines.map((line) => line.textContent)).toEqual([
      'b. Menites, Andros, Ottoman Empire (now Menites, Andros, Greece)',
      'd. Andros, Greece',
    ]);
  });

  it('Shows the empty message when the tree has no people', async () => {
    http.expectOne('/api/v1/trees/tree-1/graph').flush({ people: [], relationships: [] });
    await fixture.whenStable();

    expect(text()).toContain('No people in this tree yet.');
  });

  it('Shows "No tree has this ID." when the backend returns 404', async () => {
    http
      .expectOne('/api/v1/trees/tree-1/graph')
      .flush({ title: 'Not Found' }, { status: 404, statusText: 'Not Found' });
    await fixture.whenStable();

    expect(text()).toContain('No tree has this ID.');
  });

  it('Shows the generic error when the backend is unreachable', async () => {
    http
      .expectOne('/api/v1/trees/tree-1/graph')
      .flush(null, { status: 502, statusText: 'Bad Gateway' });
    await fixture.whenStable();

    expect(text()).toContain("Couldn't load this tree.");
  });

  it('Loads the graph again and keeps the list on screen when a person is added', async () => {
    const before: TreeGraphDto = { people: [{ id: 'p1', givenName: 'Alex', sex: 'UNKNOWN' }], relationships: [] };
    http.expectOne('/api/v1/trees/tree-1/graph').flush(before);
    await fixture.whenStable();

    const form = fixture.debugElement.query(By.directive(AddPersonForm)).componentInstance as AddPersonForm;
    form.created.emit({ id: 'p2', givenName: 'Sam', sex: 'UNKNOWN' });
    fixture.detectChanges();

    const reload = http.expectOne('/api/v1/trees/tree-1/graph');
    expect(text()).toContain('Alex');
    expect(text()).not.toContain('Loading');

    reload.flush({ people: [...before.people, { id: 'p2', givenName: 'Sam', sex: 'UNKNOWN' }], relationships: [] });
    await fixture.whenStable();
    expect(text()).toContain('Sam');
  });

  it('Shows the link form only when the tree has at least two people', async () => {
    http
      .expectOne('/api/v1/trees/tree-1/graph')
      .flush({ people: [{ id: 'p1', givenName: 'Alex', sex: 'UNKNOWN' }], relationships: [] });
    await fixture.whenStable();

    expect(fixture.debugElement.query(By.directive(LinkPeopleForm))).toBeNull();
  });
});
