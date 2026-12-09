import { Directive, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Observable } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { errorMessage } from '../core/rules';

/** Loading, busy state and error handling common to detail screens. */
@Directive()
export abstract class DetailBase<T> {
  protected readonly api = inject(ApiService);
  readonly auth = inject(AuthService);
  readonly id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id'));
  data: T | null = null;
  error = '';
  busy = false;

  protected abstract readonly path: string;

  load() {
    this.api.get<T>(`${this.path}/${this.id}`).subscribe({ next: (d) => (this.data = d), error: (e) => this.fail(e) });
  }

  run(action: Observable<unknown>, after: () => void = () => this.load()) {
    this.busy = true;
    this.error = '';
    action.subscribe({
      next: () => { this.busy = false; after(); },
      error: (e) => this.fail(e),
    });
  }

  fail(e: unknown) {
    this.busy = false;
    this.error = errorMessage(e);
  }
}
