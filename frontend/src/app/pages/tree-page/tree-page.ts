import { Component, computed, inject, input } from '@angular/core';
import { PageHeader } from '../../components/page-header/page-header';
import { TreeGraphApi } from '../../api/tree-graph.api';
import { rxResource } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { FaIconComponent } from '@fortawesome/angular-fontawesome';
import { displayName, genderIcon, lifePlaces, lifespan } from '../../shared/person-format';
import { AddPersonForm } from '../../components/forms/add-person-form/add-person-form';
import { LinkPeopleForm } from '../../components/forms/link-people-form/link-people-form';

/** Shows the people in one tree, loaded from the graph endpoint. */
@Component({
  imports: [PageHeader, AddPersonForm, LinkPeopleForm, FaIconComponent],
  selector: 'app-tree-page',
  styleUrl: './tree-page.scss',
  templateUrl: './tree-page.html',
})
export class TreePage {
  private readonly api = inject(TreeGraphApi);

  protected readonly displayName = displayName;
  protected readonly genderIcon = genderIcon;
  protected readonly lifespan = lifespan;
  protected readonly lifePlaces = lifePlaces;

  /** The tree's ID, bound from the `:treeId` route parameter. */
  readonly treeId = input.required<string>();

  /** The tree's graph; reloads whenever `treeId` changes. */
  protected readonly graph = rxResource({
    params: () => this.treeId(),
    stream: ({ params }) => this.api.load(params),
  });

  /** A message for the current load error, or `undefined` when there is none. */
  protected readonly errorMessage = computed(() => {
    const error = this.graph.error();
    if (!error) {
      return undefined;
    }

    if (error instanceof HttpErrorResponse && error.status === 404) {
      return 'No tree has this ID.';
    }

    return "Couldn't load this tree. Check that the backend is running.";
  });

  /** Loads the graph again after a form saves, so the list shows the change. */
  protected refresh(): void {
    this.graph.reload();
  }
}
