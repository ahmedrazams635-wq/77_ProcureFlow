/** Framework-free helpers. The server remains the authority; these only drive the UI. */
export interface PricedLine { quantity: number; unitPrice: number; taxRate: number; }

const cents = (value: number): number => Math.round((value + Number.EPSILON) * 100);

export function totals(lines: PricedLine[]): { subtotal: number; tax: number; total: number } {
  let subtotal = 0;
  let tax = 0;
  for (const line of lines) {
    const net = cents((line.quantity || 0) * (line.unitPrice || 0));
    subtotal += net;
    tax += Math.round((net * (line.taxRate || 0)) / 100);
  }
  return { subtotal: subtotal / 100, tax: tax / 100, total: (subtotal + tax) / 100 };
}

export function badgeTone(status: string): 'ok' | 'bad' | 'warn' | '' {
  if (['APPROVED', 'RECEIVED', 'MATCHED', 'PAID', 'CLOSED'].includes(status)) return 'ok';
  if (['REJECTED', 'CANCELLED', 'DISCREPANCY', 'SUSPENDED'].includes(status)) return 'bad';
  if (['PENDING', 'PENDING_APPROVAL', 'PARTIALLY_RECEIVED', 'VERIFIED'].includes(status)) return 'warn';
  return '';
}

export const label = (value: string): string => value.charAt(0) + value.slice(1).toLowerCase().replace(/_/g, ' ');

export function errorMessage(error: unknown): string {
  const body = (error as { error?: { detail?: string; errors?: Record<string, string> } })?.error;
  if (body?.errors) return Object.entries(body.errors).map(([field, msg]) => `${field}: ${msg}`).join('; ');
  return body?.detail ?? 'The request failed. Please try again.';
}

export const PASSWORD_PATTERN = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{10,72}$/;
