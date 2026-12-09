import { badgeTone, errorMessage, label, totals } from './rules';

describe('rules', () => {
  it('totals lines with per-line tax rounding', () => {
    expect(totals([{ quantity: 3, unitPrice: 0.335, taxRate: 10 }, { quantity: 1, unitPrice: 10, taxRate: 0 }]))
      .toEqual({ subtotal: 11.01, tax: 0.1, total: 11.11 });
  });

  it('maps statuses to tones and labels', () => {
    expect(badgeTone('DISCREPANCY')).toBe('bad');
    expect(badgeTone('DRAFT')).toBe('');
    expect(label('PENDING_APPROVAL')).toBe('Pending approval');
  });

  it('prefers field errors from the API', () => {
    expect(errorMessage({ error: { errors: { title: 'must not be blank' } } })).toBe('title: must not be blank');
    expect(errorMessage(new Error('x'))).toContain('request failed');
  });
});
