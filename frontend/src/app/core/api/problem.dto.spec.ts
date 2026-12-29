import { HttpErrorResponse } from '@angular/common/http';
import { readProblem } from './problem.dto';

describe('readProblem', () => {
  it('reads the error of the API', () => {
    const problem = { title: 'Véhicule inconnu', status: 422, code: 'UNKNOWN_VEHICLE' };

    expect(readProblem(new HttpErrorResponse({ status: 422, error: problem }))).toEqual(problem);
  });

  it('ignores any other error', () => {
    expect(readProblem(new HttpErrorResponse({ status: 502, error: '<html>' }))).toBeNull();
    expect(readProblem(new Error('offline'))).toBeNull();
  });
});
