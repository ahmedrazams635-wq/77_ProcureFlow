package com.procureflow.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public final class Money {
    private Money() {}

    public record Line(BigDecimal quantity, BigDecimal unitPrice, BigDecimal taxRate) {
        public BigDecimal net() { return round(quantity.multiply(unitPrice)); }
        public BigDecimal tax() { return round(net().multiply(taxRate).movePointLeft(2)); }
    }

    public record Totals(BigDecimal subtotal, BigDecimal tax, BigDecimal total) {}

    public static BigDecimal round(BigDecimal v) { return v.setScale(2, RoundingMode.HALF_UP); }

    /** Rounds per line so that printed lines always add up to the printed totals. */
    public static Totals totals(List<Line> lines) {
        BigDecimal sub = round(BigDecimal.ZERO), tax = round(BigDecimal.ZERO);
        for (Line l : lines) {
            sub = sub.add(l.net());
            tax = tax.add(l.tax());
        }
        return new Totals(sub, tax, sub.add(tax));
    }
}
