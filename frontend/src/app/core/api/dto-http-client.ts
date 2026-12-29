import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, defer, map } from 'rxjs';
import * as zod from 'zod';
import { OutgoingDto, parseDto } from './dto';

type QueryContent = Record<string, string | number | boolean | readonly (string | number)[]>;

export interface DtoRequest<Received, BodyValue, QueryValue> {
  readonly responseSchema: zod.ZodType<Received>;
  readonly body?: OutgoingDto<BodyValue, unknown>;
  readonly query?: OutgoingDto<QueryValue, QueryContent>;
}

type HttpMethod = 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';

@Injectable({ providedIn: 'root' })
export class DtoHttpClient {
  private readonly http = inject(HttpClient);

  request<Received, BodyValue = never, QueryValue = never>(
    method: HttpMethod,
    url: string,
    { responseSchema, body, query }: DtoRequest<Received, BodyValue, QueryValue>,
  ): Observable<Received> {
    const exchange = `${method} ${url}`;
    return defer(() =>
      this.http.request<unknown>(method, url, {
        ...(body && { body: parseDto(body.schema, body.value, `the body of ${exchange}`) }),
        ...(query && { params: parseDto(query.schema, query.value, `the query of ${exchange}`) }),
      }),
    ).pipe(map((response) => parseDto(responseSchema, response, `the response of ${exchange}`)));
  }
}
