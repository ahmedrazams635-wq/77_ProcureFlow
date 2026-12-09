export type Role = 'ADMIN' | 'PROCUREMENT_MANAGER' | 'DEPARTMENT_MANAGER' | 'EMPLOYEE' | 'SUPPLIER';
export const ROLES: Role[] = ['ADMIN', 'PROCUREMENT_MANAGER', 'DEPARTMENT_MANAGER', 'EMPLOYEE', 'SUPPLIER'];

export interface User { id: number; email: string; fullName: string; role: Role; departmentId: number | null; supplierId: number | null; active: boolean; version: number; }
export interface AuthResponse { accessToken: string; user: User; }
export interface Page<T> { content: T[]; page: number; size: number; totalElements: number; totalPages: number; }
export interface Department { id: number; code: string; name: string; annualBudget: number; version: number; }

export interface Supplier { id: number; name: string; taxId: string; email: string; category: string | null; status: string; version: number; }
export interface SupplierDetail {
  summary: Supplier; phone: string | null; address: string | null;
  contacts: { id: number; name: string; email: string; position: string | null }[];
  documents: { id: number; name: string; sizeBytes: number; uploadedAt: string }[];
  history: { type: string; status: string | null; rating: number | null; comment: string | null; at: string }[];
}

export interface Item { sku: string; description: string; quantity: number; estimatedUnitPrice: number; }
export interface Requisition { id: number; number: string; title: string; departmentId: number; requesterId: number; status: string; total: number; neededBy: string | null; version: number; }
export interface RequisitionDetail {
  summary: Requisition; justification: string | null; items: Item[]; departmentBudgetRemaining: number; canDecide: boolean;
  approvals: { round: number; level: number; requiredRole: Role; decision: string; comment: string | null; decidedAt: string | null }[];
}

export interface Order { id: number; number: string; requisitionId: number; supplierId: number; status: string; total: number; expectedDate: string | null; version: number; }
export interface OrderItem { id: number; sku: string; description: string; quantity: number; unitPrice: number; taxRate: number; receivedQuantity: number; }
export interface OrderDetail {
  summary: Order; supplierName: string; subtotal: number; taxTotal: number; items: OrderItem[]; allowedTransitions: string[];
  receipts: { id: number; number: string; note: string | null; receivedAt: string; lines: { orderItemId: number; accepted: number; damaged: number; rejected: number; reason: string | null }[] }[];
}

export interface Invoice { id: number; supplierInvoiceNo: string; purchaseOrderId: number; dueDate: string; total: number; status: string; overdue: boolean; version: number; }
export interface InvoiceDetail { summary: Invoice; lines: { orderItemId: number; quantity: number; unitPrice: number; taxRate: number }[]; receiptIds: number[]; discrepancies: string[]; note: string | null; }
export interface StockItem { id: number; sku: string; description: string; onHand: number; damaged: number; reorderLevel: number; lowStock: boolean; version: number; }
export interface Notice { id: number; message: string; link: string | null; read: boolean; createdAt: string; }
