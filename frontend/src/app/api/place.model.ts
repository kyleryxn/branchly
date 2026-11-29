/** What kind of place a place is; matches the backend's `PlaceType`. */
export type PlaceType =
  | 'COUNTRY'
  | 'STATE'
  | 'REGION'
  | 'REGIONAL_UNIT'
  | 'COUNTY'
  | 'DISTRICT'
  | 'ISLAND'
  | 'MUNICIPALITY'
  | 'CITY'
  | 'TOWN'
  | 'VILLAGE'
  | 'PARISH'
  | 'OTHER';

/** Every place type with the label the UI shows for it, largest first. */
export const PLACE_TYPES: readonly { value: PlaceType; label: string }[] = [
  { value: 'COUNTRY', label: 'Country' },
  { value: 'STATE', label: 'State / province / territory' },
  { value: 'REGION', label: 'Region' },
  { value: 'REGIONAL_UNIT', label: 'Regional unit' },
  { value: 'COUNTY', label: 'County' },
  { value: 'DISTRICT', label: 'District' },
  { value: 'ISLAND', label: 'Island' },
  { value: 'MUNICIPALITY', label: 'Municipality' },
  { value: 'CITY', label: 'City' },
  { value: 'TOWN', label: 'Town' },
  { value: 'VILLAGE', label: 'Village' },
  { value: 'PARISH', label: 'Parish' },
  { value: 'OTHER', label: 'Other' },
];

/**
 * What a place picker holds: a place chosen from the gazetteer, or text typed in for a place that isn't
 * there yet. A picker that's empty holds `null` instead.
 */
export type PlaceChoice = { readonly id: string; readonly text?: never } | { readonly text: string; readonly id?: never };

/** One place in a list or search result. */
export interface PlaceSummaryDto {
  id: string;
  type: PlaceType;
  /** The primary name. */
  name: string;
  /** The place as it reads today, smallest first: "Andros, Kyklades, Southern Aegean, Greece". */
  formatted: string;
}

/** One name of a place; the years are left out when it isn't tied to particular years. */
export interface PlaceNameDto {
  name: string;
  language?: string;
  fromYear?: number;
  toYear?: number;
}

/** A larger place that contained a place, for some years. */
export interface PlaceParentDto {
  parentId: string;
  /** The parent as it reads today. */
  parentName: string;
  fromYear?: number;
  toYear?: number;
}

/** Everything about one place, as returned by `GET /api/v1/places/{placeId}`. */
export interface PlaceDetailDto {
  id: string;
  type: PlaceType;
  primaryName: PlaceNameDto;
  alternateNames: PlaceNameDto[];
  parents: PlaceParentDto[];
  formatted: string;
  /** The place's GeoNames ID; left out when it was entered by hand. */
  geonameId?: number;
}

/** One GeoNames search result that isn't in the gazetteer yet. */
export interface GeoNamesPlaceDto {
  geonameId: number;
  name: string;
  /** GeoNames' best guess at the kind of place; it can be changed after importing. */
  type: PlaceType;
  /** The place with its region and country: "Andros, South Aegean, Greece". */
  formatted: string;
  /** The old name a historical search found the place by, such as "Erzsébetváros" for Dumbrăveni. */
  matchedName?: string;
}

/** A place name in a request body; leave out what's unknown. */
export interface PlaceNameRequest {
  name: string;
  language?: string;
  fromYear?: number;
  toYear?: number;
}

/** A parent link in a request body; leave out an open end. */
export interface PlaceParentRequest {
  parentId: string;
  fromYear?: number;
  toYear?: number;
}

/** Body for `POST /api/v1/places` and `PUT /api/v1/places/{placeId}`. */
export interface SavePlaceRequest {
  type: PlaceType;
  primaryName: PlaceNameRequest;
  alternateNames: PlaceNameRequest[];
  parents: PlaceParentRequest[];
}
