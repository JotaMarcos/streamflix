import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, of } from 'rxjs';
import { catchError, shareReplay } from 'rxjs/operators';

@Injectable({
  providedIn: 'root',
})
export class GraphQLService {
  private schema$ = this.httpClient
    .post<any>('http://localhost:8081/graphql', {
      query: `{
        __schema {
          queryType { name }
          types {
            kind name description
            fields { name type { kind name } }
          }
        }
      }`,
    })
    .pipe(
      catchError(() => of(null)),
      shareReplay(1),
    );

  constructor(private httpClient: HttpClient) {}

  getSchema(): Observable<any> {
    return this.schema$;
  }

  executeQuery(query: string, subgraph: 'catalog' | 'reviews'): Observable<any> {
    const url = subgraph === 'catalog' ? 'http://localhost:8081/graphql' : 'http://localhost:8082/graphql';
    return this.httpClient.post(url, { query }).pipe(
      catchError((error) => {
        console.error('Query execution error:', error);
        return of({ errors: [{ message: error.message }] });
      }),
    );
  }
}
