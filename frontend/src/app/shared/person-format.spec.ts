import { faGenderless, faMars, faVenus } from '@fortawesome/free-solid-svg-icons';
import { displayName, genderIcon, formatEventPlace, formatPartialDate, lifePlaces, lifespan } from './person-format';
import { PersonDto } from '../api/tree-graph.model';

/**
 * Builds a person with only the fields a test cares about.
 *
 * @param fields the fields to set on top of the defaults
 * @returns a person DTO
 */
function person(fields: Partial<PersonDto> = {}): PersonDto {
  return { id: 'p1', sex: 'UNKNOWN', ...fields };
}

describe('displayName', () => {
  it('Joins the given and family names with a space', () => {
    expect(displayName(person({ givenName: 'Alex', surname: 'Example' }))).toBe('Alex Example');
  });

  it('Shows only the family name when the given name is missing', () => {
    expect(displayName(person({ surname: 'Example' }))).toBe('Example');
  });

  it('Shows "Unknown name" when both names are missing', () => {
    expect(displayName(person())).toBe('Unknown name');
  });

  it('Leaves out a blank given name', () => {
    expect(displayName(person({ givenName: '  ', surname: 'Example' }))).toBe('Example');
  });

  it('Shows "Unknown name" when both names are blank', () => {
    expect(displayName(person({ givenName: ' ', surname: '' }))).toBe('Unknown name');
  });
});

describe('genderIcon', () => {
  it.each([
    ['MALE', faMars],
    ['FEMALE', faVenus],
    ['UNKNOWN', faGenderless],
  ] as const)('Shows %s as the %O icon', (sex, icon) => {
    expect(genderIcon(person({ sex }))).toBe(icon);
  });
});

describe('formatPartialDate', () => {
  it('Shows only the year when the month is unknown', () => {
    expect(formatPartialDate({ year: 1990 })).toBe('1990');
  });

  it('Pads the month to two digits when the day is unknown', () => {
    expect(formatPartialDate({ year: 1990, month: 1 })).toBe('Jan 1990');
  });

  it('Pads the month and day when the full date is known', () => {
    expect(formatPartialDate({ year: 1990, month: 1, day: 5 })).toBe('5 Jan 1990');
  });
});

describe('lifespan', () => {
  it('Shows a range when birth and death are both known', () => {
    expect(lifespan(person({ birthDate: { year: 1900 }, deathDate: { year: 1970 } }))).toBe(
      '1900 – 1970',
    );
  });

  it('Prefixes "b." when only the birth date is known', () => {
    expect(lifespan(person({ birthDate: { year: 1990 } }))).toBe('b. 1990');
  });

  it('Prefixes "d." when only the death date is known', () => {
    expect(lifespan(person({ deathDate: { year: 2060 } }))).toBe('d. 2060');
  });

  it('Returns empty text when neither date is known', () => {
    expect(lifespan(person())).toBe('');
  });
});

describe('formatEventPlace', () => {
  it('Shows the place as it was, then as it is now, when they differ', () => {
    expect(formatEventPlace({ id: 'x', current: 'Andros, Kyklades, Greece', historical: 'Andros, Ottoman Empire' })).toBe(
      'Andros, Ottoman Empire (now Andros, Kyklades, Greece)',
    );
  });

  it('Shows only the recorded place when there is no present-day place', () => {
    expect(formatEventPlace({ historical: 'Menites, Ottoman Empire' })).toBe('Menites, Ottoman Empire');
  });

  it('Shows only the place as it is now when nothing changed', () => {
    expect(formatEventPlace({ id: 'x', current: 'Sibiu, Romania' })).toBe('Sibiu, Romania');
  });
});

describe('lifePlaces', () => {
  it('Gives a birth line and a death line when both places are known', () => {
    expect(
      lifePlaces(person({ birthPlace: { id: 'a', current: 'Menites' }, deathPlace: { id: 'b', current: 'Athens' } })),
    ).toEqual(['b. Menites', 'd. Athens']);
  });

  it('Gives only the death line when only the death place is known', () => {
    expect(lifePlaces(person({ deathPlace: { id: 'b', current: 'Athens' } }))).toEqual(['d. Athens']);
  });

  it('Gives no lines when neither place is known', () => {
    expect(lifePlaces(person())).toEqual([]);
  });
});
