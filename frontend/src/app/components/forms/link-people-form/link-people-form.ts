import { Component, inject, input, output, signal } from '@angular/core';
import {
  AbstractControl,
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  ValidationErrors,
  Validators
} from '@angular/forms';
import { displayName } from '../../../shared/person-format';
import { problemMessage } from '../../../shared/problem-message';
import { TreeGraphApi } from '../../../api/tree-graph.api';
import { PersonDto, RelationshipDto } from '../../../api/tree-graph.model';

/**
 * Checks that the parent and child are different people.
 *
 * @param group the group with `parentId` and `childId` controls
 * @returns `{ samePerson: true }` when both are the same person, otherwise `null`
 */
function differentPeople(group: AbstractControl): ValidationErrors | null {
  const parentId = group.get('parentId')?.value;
  const childId = group.get('childId')?.value;
  if (parentId !== '' && parentId === childId) {
    return { samePerson: true };
  }
  return null;
}

/** A form that links two people in a tree as parent and child. */
@Component({
  imports: [ReactiveFormsModule],
  selector: 'app-link-people-form',
  styleUrl: './link-people-form.scss',
  templateUrl: './link-people-form.html',
})
export class LinkPeopleForm {
  private readonly api = inject(TreeGraphApi);

  /** The tree both people belong to. */
  readonly treeId = input.required<string>();

  /** The people to choose from. */
  readonly people = input.required<PersonDto[]>();

  /** Emits the saved relationship after the backend accepts it. */
  readonly created = output<RelationshipDto>();

  /** The two choices; `''` means nothing is selected yet. */
  protected readonly form = new FormGroup(
    {
      parentId: new FormControl('', { nonNullable: true, validators: Validators.required }),
      childId: new FormControl('', { nonNullable: true, validators: Validators.required }),
    },
    { validators: differentPeople },
  );

  /** Whether a save is in flight. */
  protected readonly saving = signal(false);

  /** The backend's reason the last save failed, or `undefined`. */
  protected readonly serverError = signal<string | undefined>(undefined);

  protected readonly displayName = displayName;

  /** Validates the form and, if it's valid, sends the link to the backend. */
  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.serverError.set(undefined);

    const { parentId, childId } = this.form.getRawValue();
    this.api
      .createRelationship(this.treeId(), { type: 'PARENT_CHILD', personAId: parentId, personBId: childId })
      .subscribe({
        next: (relationship) => {
          this.saving.set(false);
          this.form.reset();
          this.created.emit(relationship);
        },
        error: (error: unknown) => {
          this.saving.set(false);
          this.serverError.set(problemMessage(error, "Couldn't link these people."));
        },
      });
  }
}
