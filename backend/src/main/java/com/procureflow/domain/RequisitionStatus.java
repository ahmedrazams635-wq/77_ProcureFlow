package com.procureflow.domain;

public enum RequisitionStatus {
    DRAFT, PENDING_APPROVAL, APPROVED, REJECTED, CANCELLED, ORDERED;

    public boolean editable() { return this == DRAFT || this == REJECTED; }

    public boolean cancellable() { return this != CANCELLED && this != ORDERED; }
}
