import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { errorMessage, label } from '../core/rules';

@Component({
  standalone: true,
  imports: [FormsModule],
  template: `
    <h1>Reports</h1>
    <section class="card">
      <div class="row">
        <label>Report <select [(ngModel)]="type" (change)="load()">@for (t of types; track t) { <option [value]="t">{{ text(t) }}</option> }</select></label>
        <label>From <input type="date" [(ngModel)]="from"></label><label>To <input type="date" [(ngModel)]="to"></label>
        <button (click)="load()">Run</button><button class="secondary" (click)="csv()">Download CSV</button>
      </div>
      @if (error) { <p class="error" role="alert">{{ error }}</p> }
      <div class="scroll"><table>
        <thead><tr>@for (c of columns; track c) { <th>{{ c }}</th> }</tr></thead>
        <tbody>@for (r of rows; track $index) { <tr>@for (c of columns; track c) { <td>{{ r[c] }}</td> }</tr> }
          @empty { <tr><td class="muted">No data for this period.</td></tr> }</tbody>
      </table></div>
    </section>`,
})
export class ReportsComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly types = ['SPEND_BY_DEPARTMENT', 'SPEND_BY_MONTH', 'ORDER_STATUS', 'PENDING_APPROVALS', 'SUPPLIER_PERFORMANCE', 'INVENTORY'];
  readonly text = label;
  type = this.types[0];
  from = '';
  to = '';
  rows: Record<string, unknown>[] = [];
  columns: string[] = [];
  error = '';

  ngOnInit() { this.load(); }

  load() {
    this.error = '';
    this.api.get<Record<string, unknown>[]>(`/reports/${this.type}`, { from: this.from, to: this.to }).subscribe({
      next: (rows) => { this.rows = rows; this.columns = rows.length ? Object.keys(rows[0]) : []; },
      error: (e) => (this.error = errorMessage(e)),
    });
  }

  csv() {
    const range = new URLSearchParams(Object.entries({ from: this.from, to: this.to }).filter(([, v]) => v)).toString();
    this.api.download(`/reports/${this.type}/csv?${range}`, `${this.type.toLowerCase()}.csv`).subscribe({ error: () => (this.error = 'Download failed') });
  }
}
