package com.procureflow.domain;

import java.util.Set;

public enum OrderStatus {
    DRAFT, ISSUED, ACKNOWLEDGED, PARTIALLY_RECEIVED, RECEIVED, CLOSED, CANCELLED;

    public Set<OrderStatus> next() {
        return switch (this) {
            case DRAFT -> Set.of(ISSUED, CANCELLED);
            case ISSUED -> Set.of(ACKNOWLEDGED, PARTIALLY_RECEIVED, RECEIVED, CANCELLED);
            case ACKNOWLEDGED -> Set.of(PARTIALLY_RECEIVED, RECEIVED, CANCELLED);
            case PARTIALLY_RECEIVED -> Set.of(PARTIALLY_RECEIVED, RECEIVED, CLOSED);
            case RECEIVED -> Set.of(CLOSED);
            case CLOSED, CANCELLED -> Set.of();
        };
    }

    public boolean canBecome(OrderStatus target) { return next().contains(target); }

    public boolean receivable() { return canBecome(RECEIVED); }
}
