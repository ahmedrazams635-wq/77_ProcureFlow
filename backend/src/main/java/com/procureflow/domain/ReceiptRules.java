package com.procureflow.domain;

import java.math.BigDecimal;

public final class ReceiptRules {
    private ReceiptRules() {}

    /** Only accepted goods fulfil an order; damaged or rejected units still need to be replaced. */
    public static BigDecimal applyReceipt(BigDecimal ordered, BigDecimal alreadyAccepted,
                                          BigDecimal accepted, BigDecimal damaged, BigDecimal rejected, String reason) {
        if (accepted.signum() < 0 || damaged.signum() < 0 || rejected.signum() < 0)
            throw new IllegalArgumentException("Quantities cannot be negative");
        if (accepted.add(damaged).add(rejected).signum() == 0)
            throw new IllegalArgumentException("A receipt line needs a quantity");
        if (damaged.add(rejected).signum() > 0 && (reason == null || reason.isBlank()))
            throw new IllegalArgumentException("A reason is required for damaged or rejected goods");
        BigDecimal result = alreadyAccepted.add(accepted);
        if (result.compareTo(ordered) > 0)
            throw new IllegalArgumentException("Accepted quantity exceeds the ordered quantity");
        return result;
    }
}
