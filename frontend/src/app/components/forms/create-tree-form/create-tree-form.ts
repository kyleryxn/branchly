import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { TreesApi } from '../../../api/trees.api';
import { Router } from '@angular/router';
import { optionalText } from '../../../shared/person-form.validators';
import { problemMessage } from '../../../shared/problem-message';

/** A form that creates a tree and then opens it. */
@Component({
  imports: [
    ReactiveFormsModule
  ],
  selector: 'app-create-tree-form',
  styleUrl: './create-tree-form.scss',
  templateUrl: './create-tree-form.html',
})
export class CreateTreeForm {
  private readonly api = inject(TreesApi);
  private readonly router = inject(Router);

  /** The tree's name (required, not just spaces) and optional description. */
  protected readonly form = new FormGroup({
    name: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/\S/)]
    }),
    description: new FormControl('', { nonNullable: true })
  });

  /** Whether a save is in flight. */
  protected readonly saving = signal(false);

  /** The backend's reason the last save failed, or `undefined`. */
  protected readonly serverError = signal<string | undefined>(undefined);

  /** Validates the form, creates the tree, and opens it. */
  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.saving.set(true);
    this.serverError.set(undefined);

    const { name, description } = this.form.getRawValue();
    this.api.createTree({ name: name.trim(), description: optionalText(description) }).subscribe({
      next: (tree) => {
        this.saving.set(false);
        void this.router.navigate(['/trees', tree.id]);
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.serverError.set(problemMessage(error, "Couldn't create the tree."));
      },
    });
  }
}


