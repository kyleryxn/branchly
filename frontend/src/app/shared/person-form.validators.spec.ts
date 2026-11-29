import { FormControl, FormGroup } from '@angular/forms';
import { nameRequiredValidator, optionalText, partialDateGroup, toPartialDateRequest } from './person-form.validators';

describe('partialDateGroup', () => {
  it('Is valid when every part is empty', () => {
    expect(partialDateGroup().valid).toBe(true);
  });

  it('Is valid when only the year is filled in', () => {
    const group = partialDateGroup();
    group.setValue({year: 1900, month: null, day: null});

    expect(group.valid).toBe(true);
  });

  it('Requires a year when a month is filled in', () => {
    const group = partialDateGroup();
    group.setValue({year: null, month: 2, day: null});

    expect(group.hasError('yearRequired')).toBe(true);
  });

  it('Requires a month when a day is filled in', () => {
    const group = partialDateGroup();
    group.setValue({year: 1900, month: null, day: 1});

    expect(group.hasError('monthRequired')).toBe(true);
  });

  it('Rejects a month outside 1 to 12', () => {
    const group = partialDateGroup();
    group.setValue({year: 1900, month: 13, day: null});

    expect(group.controls.month.hasError('max')).toBe(true);
  });
});

describe('toPartialDateRequest', () => {
  it('Returns undefined when no year was entered', () => {
    expect(toPartialDateRequest({year: null, month: null, day: null})).toBeUndefined();
  });

  it('Leaves out the parts that are unknown', () => {
    expect(toPartialDateRequest({year: 1900, month: 2, day: null})).toEqual({year: 1900, month: 2});
  });

  it('Includes every part of a full date', () => {
    expect(toPartialDateRequest({year: 1900, month: 2, day: 1})).toEqual({year: 1900, month: 2, day: 1});
  });
});

describe('nameRequiredValidator', () => {
  /**
   * Builds a name group with the given values.
   *
   * @param givenName the given name input
   * @param surname the surname input
   * @returns the group, with the validator attached
   */
  function names(givenName: string, surname: string): FormGroup {
    return new FormGroup(
      {givenName: new FormControl(givenName), surname: new FormControl(surname)},
      {validators: nameRequiredValidator},
    );
  }

  it('Fails when both names are blank', () => {
    expect(names('  ', '').hasError('nameRequired')).toBe(true);
  });

  it('Passes when only the surname is filled in', () => {
    expect(names('', 'Example').valid).toBe(true);
  });
});

describe('optionalText', () => {
  it('Trims surrounding spaces', () => {
    expect(optionalText('  Alex ')).toBe('Alex');
  });

  it('Returns undefined for blank text', () => {
    expect(optionalText('   ')).toBeUndefined();
  });
});
