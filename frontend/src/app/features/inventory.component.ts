import { DatePipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Page, StockItem } from '../core/models';
import { errorMessage } from '../core/rules';
import { PagerComponent } from '../shared/ui';

interface Movement { id: number; type: string; quantity: number; reference: string; at: string; }

@Component({
  standalone: true,
  imports: [DatePipe, FormsModule, PagerComponent],
  template: `
    <h1>Inventory</h1>
    @if (error) { <p class="error" role="alert">{{ error }}</p> }
    <section class="card">
      <form class="row" (ngSubmit)="load(0)"><label>Search <input name="q" [(ngModel)]="q"></label><button>Apply</button></form>
      <div class="scroll"><table><thead><tr><th>SKU</th><th>Description</th><th>On hand</th><th>Damaged</th><th></th></tr></thead><tbody>
        @for (i of data?.content ?? []; track i.id) {
          <tr><td>{{ i.sku }}</td><td>{{ i.description }}</td><td>{{ i.onHand }} @if (i.lowStock) { <span class="badge warn">Low</span> }</td><td>{{ i.damaged }}</td>
            <td><button class="secondary" (click)="select(i)">Movements</button></td></tr>
        }
      </tbody></table></div>
      <pf-pager [page]="data?.page ?? 0" [pages]="data?.totalPages ?? 0" [total]="data?.totalElements ?? 0" (go)="load($event)" />
    </section>
    @if (selected; as s) {
      <section class="card"><h2>Stock movements: {{ s.sku }}</h2>
        @if (auth.hasRole('ADMIN', 'PROCUREMENT_MANAGER')) {
          <div class="row"><label>Type <select [(ngModel)]="type"><option value="ISSUE">Issue</option><option value="ADJUSTMENT">Adjustment</option></select></label>
            <label>Quantity <input type="number" [(ngModel)]="quantity"></label><label>Reference <input [(ngModel)]="reference" maxlength="60"></label>
            <button [disabled]="!quantity || !reference.trim()" (click)="adjust(s)">Record</button></div>
        }
        @for (m of movements; track m.id) { <p>{{ m.at | date: 'medium' }} · {{ m.type }} · {{ m.quantity }} · {{ m.reference }}</p> }
      </section>
    }`,
})
export class InventoryComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly auth = inject(AuthService);
  data: Page<StockItem> | null = null;
  selected: StockItem | null = null;
  movements: Movement[] = [];
  q = '';
  type = 'ISSUE';
  quantity = 0;
  reference = '';
  error = '';

  ngOnInit() { this.load(0); }

  load(page: number) {
    this.api.get<Page<StockItem>>('/inventory', { page, q: this.q }).subscribe({ next: (d) => (this.data = d), error: (e) => (this.error = errorMessage(e)) });
  }

  select(item: StockItem) {
    this.selected = item;
    this.api.get<Page<Movement>>(`/inventory/${item.id}/movements`, { size: 50 }).subscribe((p) => (this.movements = p.content));
  }

  adjust(item: StockItem) {
    this.error = '';
    this.api.post<StockItem>(`/inventory/${item.id}/adjustments`, { type: this.type, quantity: this.quantity, reference: this.reference, version: item.version })
      .subscribe({ next: (updated) => { this.quantity = 0; this.reference = ''; this.load(this.data?.page ?? 0); this.select(updated); }, error: (e) => (this.error = errorMessage(e)) });
  }
}
