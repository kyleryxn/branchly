import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { LinkPeopleForm } from './link-people-form';
import { PersonDto, RelationshipDto } from '../../../api/tree-graph.model';
import { choose, submit, textOf } from '../../../testing/dom';

describe('LinkPeopleForm', () => {
  const url = '/api/v1/trees/tree-1/relationships';
  const people: PersonDto[] = [
    { id: 'parent', givenName: 'Pat', sex: 'UNKNOWN' },
    { id: 'child', givenName: 'Chris', sex: 'UNKNOWN' },
  ];
  let fixture: ComponentFixture<LinkPeopleForm>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [LinkPeopleForm],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(LinkPeopleForm);
    fixture.componentRef.setInput('treeId', 'tree-1');
    fixture.componentRef.setInput('people', people);
    await fixture.whenStable();
  });

  afterEach(() => {
    http.verify();
  });

  it('Lists every person as a choice', () => {
    expect(textOf(fixture)).toContain('Pat');
    expect(textOf(fixture)).toContain('Chris');
  });

  it('Posts a parent-child link with the parent as person A', () => {
    choose(fixture, '#parent', 'parent');
    choose(fixture, '#child', 'child');
    submit(fixture);

    const request = http.expectOne(url);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ type: 'PARENT_CHILD', personAId: 'parent', personBId: 'child' });
  });

  it('Shows an error and sends nothing when the same person is chosen twice', async () => {
    choose(fixture, '#parent', 'parent');
    choose(fixture, '#child', 'parent');
    submit(fixture);
    await fixture.whenStable();

    http.expectNone(url);
    expect(textOf(fixture)).toContain("A person can't be their own parent.");
  });

  it('Shows an error and sends nothing when a choice is missing', async () => {
    choose(fixture, '#parent', 'parent');
    submit(fixture);
    await fixture.whenStable();

    http.expectNone(url);
    expect(textOf(fixture)).toContain('Choose both a parent and a child.');
  });

  it('Emits the saved relationship when the backend accepts it', async () => {
    const saved: RelationshipDto = { id: 'r1', type: 'PARENT_CHILD', personAId: 'parent', personBId: 'child' };
    let emitted: RelationshipDto | undefined;
    fixture.componentInstance.created.subscribe((relationship) => (emitted = relationship));

    choose(fixture, '#parent', 'parent');
    choose(fixture, '#child', 'child');
    submit(fixture);
    http.expectOne(url).flush(saved, { status: 201, statusText: 'Created' });
    await fixture.whenStable();

    expect(emitted).toEqual(saved);
  });

  it("Shows the backend's detail when the link would make a cycle", async () => {
    choose(fixture, '#parent', 'parent');
    choose(fixture, '#child', 'child');
    submit(fixture);
    http
      .expectOne(url)
      .flush({ detail: 'That link would make a person their own ancestor' }, { status: 409, statusText: 'Conflict' });
    await fixture.whenStable();

    expect(textOf(fixture)).toContain('That link would make a person their own ancestor');
  });
});
