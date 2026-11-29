/** A person's sex as recorded in the sources. */
export type Sex = 'MALE' | 'FEMALE' | 'UNKNOWN';

/** A date known to the year, the month, or the day. */
export interface PartialDateDto {
  year: number;
  month?: number;
  day?: number;
}

/** Where a life event happened, formatted by the backend. */
export interface PersonPlaceDto {
  /** The present-day place's ID; left out when it's only typed text, or unknown. */
  id?: string;
  /** The place as it reads today; left out when only the recorded place is known. */
  current?: string;
  /** The place as recorded at the time, or as it read in the event's year; left out when it's the same as today. */
  historical?: string;
}

/** A person in the tree graph response. */
export interface PersonDto {
  id: string;
  givenName?: string;
  surname?: string;
  sex: Sex;
  birthDate?: PartialDateDto;
  birthPlace?: PersonPlaceDto;
  deathDate?: PartialDateDto;
  deathPlace?: PersonPlaceDto;
}

/** The kind of edge between two people. */
export type RelationshipType = 'PARENT_CHILD' | 'PARTNER';

/** A relationship edge in the tree graph response. */
export interface RelationshipDto {
  id: string;
  personAId: string;
  personBId: string;
  type: RelationshipType;
}

/** A tree's people and relationships, as returned by `GET /api/v1/trees/{treeId}/graph`. */
export interface TreeGraphDto {
  people: PersonDto[];
  relationships: RelationshipDto[];
}

/** A partial date in a request body; `month` and `day` are left out when unknown. */
export interface PartialDateRequest {
  year: number;
  month?: number;
  day?: number;
}

/** Body for `POST /api/v1/trees/{treeId}/people`. Leave a field out when it's unknown. */
export interface CreatePersonRequest {
  givenName?: string;
  surname?: string;
  sex?: Sex;
  birthDate?: PartialDateRequest;
  birthPlaceId?: string;
  /** The birth place as typed, when it isn't in the gazetteer yet; send this or `birthPlaceId`, not both. */
  birthPlaceText?: string;
  /** The birth place as recorded at the time, such as "Menites, Ottoman Empire". */
  birthPlaceRecorded?: string;
  deathDate?: PartialDateRequest;
  deathPlaceId?: string;
  /** The death place as typed, when it isn't in the gazetteer yet; send this or `deathPlaceId`, not both. */
  deathPlaceText?: string;
  /** The death place as recorded at the time. */
  deathPlaceRecorded?: string;
}

/** Body for `POST /api/v1/trees/{treeId}/relationships`. For `PARENT_CHILD`, A is the parent and B the child. */
export interface CreateRelationshipRequest {
  personAId: string;
  personBId: string;
  type: RelationshipType;
}
