import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, Input, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ApiService } from '../core/api.service';
import { Page } from '../core/models';
import { errorMessage, label } from '../core/rules';
import { PagerComponent, StatusBadgeComponent } from './ui';

export interface Column { key: string; title: string; type?: 'money' | 'date' | 'status' | 'number'; sortable?: boolean; }
export interface ListConfig { endpoint: string; columns: Column[]; search?: boolean; statuses?: string[]; rowLink?: string; }

type Row = Record<string, any>;

/** Server-side search, filter, sort and pagination, shared by every list screen. */
@Component({
  selector: 'pf-table',
  standalone: true,
  imports: [FormsModule, DatePipe, DecimalPipe, PagerComponent, StatusBadgeComponent],
  template: `
    <div class="card">
      <form class="row" (ngSubmit)="load(0)">
        @if (config.search !== false) { <label>Search <input name="q" [(ngModel)]="q" maxlength="80"></label> }
        @if (config.statuses) {
          <label>Status
            <select name="status" [(ngModel)]="status" (change)="load(0)">
              <option value="">All</option>
              @for (s of config.statuses; track s) { <option [value]="s">{{ text(s) }}</option> }
            </select>
          </label>
        }
        <button type="submit">Apply</button>
      </form>
      @if (error) { <p class="error" role="alert">{{ error }}</p> }
      <div class="scroll">
        <table>
          <thead><tr>
            @for (c of config.columns; track c.key) {
              <th scope="col">
                @if (c.sortable) { <button type="button" class="secondary" (click)="sortBy(c.key)">{{ c.title }} ↕</button> } @else { {{ c.title }} }
              </th>
            }
          </tr></thead>
          <tbody>
            @for (row of data?.content ?? []; track row['id']) {
              <tr>
                @for (c of config.columns; track c.key; let first = $first) {
                  <td>
                    @if (first && config.rowLink) { <a href="{{ config.rowLink }}/{{ row['id'] }}" (click)="open($event, row)">{{ row[c.key] }}</a> }
                    @else if (c.type === 'status') { <pf-status [value]="row[c.key]" /> }
                    @else if (c.type === 'money') { {{ row[c.key] | number: '1.2-2' }} }
                    @else if (c.type === 'number') { {{ row[c.key] | number }} }
                    @else if (c.type === 'date') { {{ row[c.key] | date: 'mediumDate' }} }
                    @else { {{ row[c.key] }} }
                  </td>
                }
              </tr>
            } @empty { <tr><td [attr.colspan]="config.columns.length" class="muted">{{ data ? 'No records found.' : 'Loading…' }}</td></tr> }
          </tbody>
        </table>
      </div>
      <pf-pager [page]="data?.page ?? 0" [pages]="data?.totalPages ?? 0" [total]="data?.totalElements ?? 0" (go)="load($event)" />
    </div>`,
})
export class DataTableComponent implements OnInit {
  @Input({ required: true }) config!: ListConfig;
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  data: Page<Row> | null = null;
  q = '';
  status = '';
  sort = '';
  error = '';
  readonly text = label;

  ngOnInit() { this.load(0); }

  load(page: number) {
    this.error = '';
    this.api.get<Page<Row>>(this.config.endpoint, { page, size: 20, q: this.q, status: this.status, sort: this.sort }).subscribe({
      next: (data) => (this.data = data),
      error: (e) => (this.error = errorMessage(e)),
    });
  }

  sortBy(key: string) {
    this.sort = this.sort === `${key},asc` ? `${key},desc` : `${key},asc`;
    this.load(0);
  }

  open(event: Event, row: Row) {
    event.preventDefault();
    void this.router.navigate([this.config.rowLink, row['id']]);
  }
}
