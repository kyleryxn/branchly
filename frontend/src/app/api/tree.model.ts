/** A tree as returned by `POST /api/v1/trees` and `GET /api/v1/trees/{treeId}`. */
export interface TreeDto {
  id: string;
  name: string;
  description?: string;
  createdAt: string;
}

/** Body for `POST /api/v1/trees`. */
export interface CreateTreeRequest {
  name: string;
  description?: string;
}
