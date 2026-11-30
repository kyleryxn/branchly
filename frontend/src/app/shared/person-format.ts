import { IconDefinition } from '@fortawesome/angular-fontawesome';
import { faGenderless, faMars, faVenus } from '@fortawesome/free-solid-svg-icons';
import { PartialDateDto, PersonDto, PersonPlaceDto } from '../api/tree-graph.model';

/** Month abbreviations, January first, as used in genealogy records. */
const MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];

/**
 * Builds the name shown for a person.
 *
 * @param person the person to name
 * @returns given and family name joined by a space, or "Unknown name" when both are missing
 */
export function displayName(person: PersonDto): string {
  const name = [person.givenName, person.surname]
    .filter((part) => part !== undefined && part.trim() !== '')
    .join(' ');

  if (name === '') {
    return 'Unknown name';
  }

  return name;
}

/**
 * Picks the Font Awesome icon shown next to a person's name for their sex.
 *
 * @param person the person
 * @returns the Mars symbol for male, the Venus symbol for female, or the genderless circle when unknown
 * @throws Error if the sex isn't one the API sends
 */
export function genderIcon(person: PersonDto): IconDefinition {
  switch (person.sex) {
    case 'MALE':
      return faMars;
    case 'FEMALE':
      return faVenus;
    case 'UNKNOWN':
      return faGenderless;
    default:
      throw new Error(`Unknown gender: ${person.sex}`);
  }
}

/**
 * Formats a partial date as ISO-style text at whatever precision is known.
 *
 * @param date the date, known to the year, month, or day
 * @returns "1990", "1990-01", or "1990-01-05"
 */
export function formatPartialDate(date: PartialDateDto): string {
  const parts = [String(date.year)];

  if (date.month !== undefined) {
    parts.unshift(MONTHS[date.month - 1]);

    if (date.day !== undefined) {
      parts.unshift(String(date.day));
    }
  }

  return parts.join(' ');
}

/**
 * Builds the birth–death text shown next to a person's name.
 *
 * @param person the person whose dates to show
 * @returns "1990-01-05 – 2060", "b. 1990", "d. 2060", or an empty string when neither is known
 */
export function lifespan(person: PersonDto): string {
  const birth = person.birthDate ? formatPartialDate(person.birthDate) : undefined;
  const death = person.deathDate ? formatPartialDate(person.deathDate) : undefined;

  if (birth && death) {
    return `${birth} – ${death}`;
  }

  if (birth) {
    return `b. ${birth}`;
  }

  if (death) {
    return `d. ${death}`;
  }

  return '';
}

/**
 * Formats where an event happened: as it was then, with today's form after it when they differ.
 *
 * @param place the event's place
 * @returns "Andros, Ottoman Empire (now Andros, Kyklades, Southern Aegean, Greece)", or just today's form
 */
export function formatEventPlace(place: PersonPlaceDto): string {
  if (place.historical && place.current) {
    return `${place.historical} (now ${place.current})`;
  }

  return place.historical ?? place.current ?? '';
}

/**
 * Builds the lines shown under a person's name for where they were born and died.
 *
 * @param person the person whose places to show
 * @returns up to two lines, "b. …" then "d. …"; empty when neither place is known
 */
export function lifePlaces(person: PersonDto): string[] {
  const lines: string[] = [];

  if (person.birthPlace) {
    lines.push(`b. ${formatEventPlace(person.birthPlace)}`);
  }

  if (person.deathPlace) {
    lines.push(`d. ${formatEventPlace(person.deathPlace)}`);
  }

  return lines;
}
