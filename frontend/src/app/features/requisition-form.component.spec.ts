import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RequisitionFormComponent } from './requisition-form.component';

describe('RequisitionFormComponent', () => {
  function create() {
    TestBed.configureTestingModule({ imports: [RequisitionFormComponent], providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()] });
    const fixture = TestBed.createComponent(RequisitionFormComponent);
    fixture.detectChanges();
    return fixture;
  }

  it('cannot be saved until required fields are valid', () => {
    const fixture = create();
    const button: HTMLButtonElement = fixture.nativeElement.querySelector('button[type=submit]');
    expect(button.disabled).toBeTrue();
    fixture.componentInstance.form.patchValue({ title: 'Chairs', items: [{ sku: 'CH-1', description: 'Chair', quantity: 2, estimatedUnitPrice: 40 }] });
    fixture.detectChanges();
    expect(button.disabled).toBeFalse();
    expect(fixture.componentInstance.total).toBe(80);
  });

  it('rejects zero quantities', () => {
    const fixture = create();
    fixture.componentInstance.items.at(0).patchValue({ quantity: 0 });
    expect(fixture.componentInstance.items.at(0).get('quantity')!.valid).toBeFalse();
  });
});
