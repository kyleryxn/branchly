/** Calls the backend's tree endpoints that aren't about one tree's contents. */
import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { CreateTreeRequest, TreeDto } from './tree.model';
import { Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class TreesApi {
  private readonly http = inject(HttpClient);

  /**
   * Creates a tree.
   *
   * @param request the tree's name and optional description
   * @returns an observable that emits the saved tree once
   */
  createTree(request: CreateTreeRequest): Observable<TreeDto> {
    return this.http.post<TreeDto>('/api/v1/trees', request);
  }
}
