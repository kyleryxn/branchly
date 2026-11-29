/** Calls the backend's gazetteer endpoints. */
import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { GeoNamesPlaceDto, PlaceDetailDto, PlaceSummaryDto, SavePlaceRequest } from './place.model';

@Injectable({ providedIn: 'root' })
export class PlacesApi {
  private readonly http = inject(HttpClient);

  /**
   * Lists places, optionally only those with a name containing some text.
   *
   * @param query text to search every name for; leave out to list every place
   * @returns an observable that emits the matching places once, sorted by how they read today
   */
  list(query?: string): Observable<PlaceSummaryDto[]> {
    const params = query ? new HttpParams().set('q', query) : undefined;
    return this.http.get<PlaceSummaryDto[]>('/api/v1/places', { params });
  }

  /**
   * Loads one place with all its names and parents.
   *
   * @param placeId the place's ID
   * @returns an observable that emits the place once
   */
  get(placeId: string): Observable<PlaceDetailDto> {
    return this.http.get<PlaceDetailDto>(this.placeUrl(placeId));
  }

  /**
   * Adds a place.
   *
   * @param request the place's type, names, and parents
   * @returns an observable that emits the saved place once
   */
  create(request: SavePlaceRequest): Observable<PlaceDetailDto> {
    return this.http.post<PlaceDetailDto>('/api/v1/places', request);
  }

  /**
   * Replaces a place, including all of its names and parents.
   *
   * @param placeId the place's ID
   * @param request the place's new type, names, and parents
   * @returns an observable that emits the saved place once
   */
  update(placeId: string, request: SavePlaceRequest): Observable<PlaceDetailDto> {
    return this.http.put<PlaceDetailDto>(this.placeUrl(placeId), request);
  }

  /**
   * Searches GeoNames for present-day places that aren't in the gazetteer yet, or for historical places.
   *
   * @param query the text to search for
   * @param historical `true` to find only historical places, such as former countries
   * @returns an observable that emits the matches once, best first
   */
  searchGeoNames(query: string, historical = false): Observable<GeoNamesPlaceDto[]> {
    let params = new HttpParams().set('q', query);
    if (historical) {
      params = params.set('historical', true);
    }
    return this.http.get<GeoNamesPlaceDto[]>('/api/v1/places/geonames', { params });
  }

  /**
   * Imports a place from GeoNames with the larger places it lies in, or finds it if it's already imported.
   *
   * @param geonameId the place's GeoNames ID
   * @returns an observable that emits the place in the gazetteer once
   */
  importGeoNames(geonameId: number): Observable<PlaceDetailDto> {
    return this.http.post<PlaceDetailDto>(`/api/v1/places/geonames/${geonameId}`, null);
  }

  /**
   * Builds the URL for one place.
   *
   * @param placeId the place's ID
   * @returns `/api/v1/places/{placeId}` with the ID URL-encoded
   */
  private placeUrl(placeId: string): string {
    return `/api/v1/places/${encodeURIComponent(placeId)}`;
  }
}
