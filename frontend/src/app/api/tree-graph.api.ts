/** Calls the backend's tree graph endpoint. */
import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  CreatePersonRequest,
  CreateRelationshipRequest,
  PersonDto,
  RelationshipDto,
  TreeGraphDto,
} from './tree-graph.model';

@Injectable({ providedIn: 'root' })
export class TreeGraphApi {
  private readonly http = inject(HttpClient);

  /**
   * Loads a tree's people and relationships.
   *
   * @param treeId the tree's ID
   * @returns an observable that emits the tree's graph once
   */
  load(treeId: string): Observable<TreeGraphDto> {
    return this.http.get<TreeGraphDto>(`${this.treeUrl(treeId)}/graph`);
  }

  /**
   * Adds a person to a tree.
   *
   * @param treeId the tree's ID
   * @param request the person's names, sex, and life dates
   * @returns an observable that emits the saved person once
   */
  createPerson(treeId: string, request: CreatePersonRequest): Observable<PersonDto> {
    return this.http.post<PersonDto>(`${this.treeUrl(treeId)}/people`, request);
  }

  /**
   * Links two people in a tree.
   *
   * @param treeId the tree's ID
   * @param request the relationship type and its two people
   * @returns an observable that emits the saved relationship once
   */
  createRelationship(
    treeId: string,
    request: CreateRelationshipRequest,
  ): Observable<RelationshipDto> {
    return this.http.post<RelationshipDto>(`${this.treeUrl(treeId)}/relationships`, request);
  }

  /**
   * Builds the base URL for one tree.
   *
   * @param treeId the tree's ID
   * @returns `/api/v1/trees/{treeId}` with the ID URL-encoded
   */
  private treeUrl(treeId: string): string {
    return `/api/v1/trees/${encodeURIComponent(treeId)}`;
  }
}
