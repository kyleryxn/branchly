import { Component, inject, input, output, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { TreeGraphApi } from '../../../api/tree-graph.api';
import { CreatePersonRequest, PersonDto, Sex } from '../../../api/tree-graph.model';
import { PlaceChoice } from '../../../api/place.model';
import {
  nameRequiredValidator,
  optionalText,
  partialDateGroup,
  toPartialDateRequest
} from "../../../shared/person-form.validators";
import { problemMessage } from '../../../shared/problem-message';
import { PlacePicker } from '../../place-picker/place-picker';
import { RecordedPlaceInput } from '../../recorded-place-input/recorded-place-input';

/** A form that adds one person to a tree. */
@Component({
  imports: [ReactiveFormsModule, PlacePicker, RecordedPlaceInput],
  selector: 'app-add-person-form',
  styleUrl: './add-person-form.scss',
  templateUrl: './add-person-form.html',
})
export class AddPersonForm {
  private readonly api = inject(TreeGraphApi);

  protected readonly days = Array.from({length: 31}, (_, i) => i + 1);
  protected readonly months = [
    'January', 'February', 'March',
    'April', 'May', 'June',
    'July', 'August', 'September',
    'October', 'November', 'December'
  ];

  /** The tree the person is added to. */
  readonly treeId = input.required<string>();

  /** Emits the saved person after the backend accepts it. */
  readonly created = output<PersonDto>();

  /** The form's controls; `nonNullable` text controls reset to `''`, not `null`. */
  protected readonly form = new FormGroup(
    {
      givenName: new FormControl('', {nonNullable: true}),
      surname: new FormControl('', {nonNullable: true}),
      sex: new FormControl<Sex>('UNKNOWN', {nonNullable: true}),
      birthDate: partialDateGroup(),
      birthPlace: new FormControl<PlaceChoice | null>(null),
      birthPlaceRecorded: new FormControl('', {nonNullable: true}),
      deathDate: partialDateGroup(),
      deathPlace: new FormControl<PlaceChoice | null>(null),
      deathPlaceRecorded: new FormControl('', {nonNullable: true}),
    },
    {validators: [nameRequiredValidator]}
  );

  /** Whether a save is in flight; disables the submit button so it can't be sent twice. */
  protected readonly saving = signal(false);

  /** The backend's reason the last save failed, or `undefined`. */
  protected readonly serverError = signal<string | undefined>(undefined);

  /** Validates the form and, if it's valid, sends it to the backend. */
  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.saving.set(true);
    this.serverError.set(undefined);

    this.api.createPerson(this.treeId(), this.toRequest()).subscribe({
      next: (person) => {
        this.saving.set(false);
        this.form.reset();
        this.created.emit(person);
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.serverError.set(problemMessage(error, "Couldn't add this person."));
      },
    });
  }

  /**
   * Builds the request body from the form, leaving out everything that's unknown.
   *
   * @returns the request body
   */
  private toRequest(): CreatePersonRequest {
    const value = this.form.getRawValue();
    return {
      givenName: optionalText(value.givenName),
      surname: optionalText(value.surname),
      sex: value.sex,
      birthDate: toPartialDateRequest(value.birthDate),
      birthPlaceId: value.birthPlace?.id,
      birthPlaceText: value.birthPlace?.text,
      birthPlaceRecorded: optionalText(value.birthPlaceRecorded),
      deathDate: toPartialDateRequest(value.deathDate),
      deathPlaceId: value.deathPlace?.id,
      deathPlaceText: value.deathPlace?.text,
      deathPlaceRecorded: optionalText(value.deathPlaceRecorded),
    };
  }
}
