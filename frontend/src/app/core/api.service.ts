import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, tap } from 'rxjs';

export type Query = Record<string, string | number | null | undefined>;

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/v1';

  get<T>(path: string, query: Query = {}): Observable<T> {
    let params = new HttpParams();
    for (const [key, value] of Object.entries(query)) {
      if (value !== null && value !== undefined && value !== '') params = params.set(key, value);
    }
    return this.http.get<T>(this.base + path, { params });
  }

  post<T>(path: string, body: unknown = {}): Observable<T> { return this.http.post<T>(this.base + path, body); }
  put<T>(path: string, body: unknown): Observable<T> { return this.http.put<T>(this.base + path, body); }
  patch<T>(path: string): Observable<T> { return this.http.patch<T>(this.base + path, {}); }
  delete<T>(path: string): Observable<T> { return this.http.delete<T>(this.base + path); }

  /** Downloads go through HttpClient so that the bearer token is attached. */
  download(path: string, fileName: string): Observable<Blob> {
    return this.http.get(this.base + path, { responseType: 'blob' }).pipe(
      tap((blob) => {
        const url = URL.createObjectURL(blob);
        const link = Object.assign(document.createElement('a'), { href: url, download: fileName });
        link.click();
        URL.revokeObjectURL(url);
      }),
    );
  }
}
