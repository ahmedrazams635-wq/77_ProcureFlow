import { TestBed } from '@angular/core/testing';
import { StatusBadgeComponent } from './ui';

describe('StatusBadgeComponent', () => {
  it('shows a readable label with a tone', () => {
    const fixture = TestBed.createComponent(StatusBadgeComponent);
    fixture.componentRef.setInput('value', 'PARTIALLY_RECEIVED');
    fixture.detectChanges();
    const badge: HTMLElement = fixture.nativeElement.querySelector('span');
    expect(badge.textContent).toBe('Partially received');
    expect(badge.classList).toContain('warn');
  });
});
