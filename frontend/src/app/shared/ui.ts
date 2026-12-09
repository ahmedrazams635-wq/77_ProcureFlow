import { Component, EventEmitter, Input, Output } from '@angular/core';
import { badgeTone, label } from '../core/rules';

@Component({
  selector: 'pf-status',
  standalone: true,
  template: `<span class="badge {{ tone }}">{{ text }}</span>`,
})
export class StatusBadgeComponent {
  @Input({ required: true }) value!: string;
  get tone() { return badgeTone(this.value); }
  get text() { return label(this.value); }
}

@Component({
  selector: 'pf-pager',
  standalone: true,
  template: `
    <div class="row spread" role="navigation" aria-label="Pagination">
      <span class="muted">{{ total }} records · page {{ page + 1 }} of {{ pages || 1 }}</span>
      <span class="row">
        <button type="button" class="secondary" [disabled]="page === 0" (click)="go.emit(page - 1)">Previous</button>
        <button type="button" class="secondary" [disabled]="page + 1 >= pages" (click)="go.emit(page + 1)">Next</button>
      </span>
    </div>`,
})
export class PagerComponent {
  @Input() page = 0;
  @Input() pages = 0;
  @Input() total = 0;
  @Output() readonly go = new EventEmitter<number>();
}
