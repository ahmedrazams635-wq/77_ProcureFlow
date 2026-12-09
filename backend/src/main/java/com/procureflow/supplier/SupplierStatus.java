package com.procureflow.supplier;

import java.util.Set;

public enum SupplierStatus {
    PENDING, VERIFIED, APPROVED, REJECTED, SUSPENDED;

    public Set<SupplierStatus> next() {
        return switch (this) {
            case PENDING -> Set.of(VERIFIED, REJECTED);
            case VERIFIED -> Set.of(APPROVED, REJECTED);
            case APPROVED -> Set.of(SUSPENDED);
            case SUSPENDED -> Set.of(APPROVED, REJECTED);
            case REJECTED -> Set.of(PENDING);
        };
    }
}
