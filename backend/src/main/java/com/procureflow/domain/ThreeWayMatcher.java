package com.procureflow.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Compares an invoice line with the purchase order line and the goods actually accepted. */
public final class ThreeWayMatcher {
    /** Unit price may differ by at most 1% from the ordered price. */
    public static final BigDecimal PRICE_TOLERANCE = new BigDecimal("0.01");

    private ThreeWayMatcher() {}

    public record Input(String sku, BigDecimal orderedPrice, BigDecimal orderedTaxRate,
                        BigDecimal acceptedQty, BigDecimal previouslyInvoicedQty,
                        BigDecimal invoicedQty, BigDecimal invoicedPrice, BigDecimal invoicedTaxRate) {}

    public static List<String> match(List<Input> lines) {
        List<String> problems = new ArrayList<>();
        for (Input l : lines) {
            BigDecimal open = l.acceptedQty().subtract(l.previouslyInvoicedQty()).max(BigDecimal.ZERO);
            if (l.invoicedQty().compareTo(open) > 0) {
                problems.add("%s: invoiced quantity %s exceeds accepted, uninvoiced quantity %s"
                        .formatted(l.sku(), l.invoicedQty().toPlainString(), open.toPlainString()));
            }
            BigDecimal allowed = l.orderedPrice().multiply(PRICE_TOLERANCE);
            if (l.invoicedPrice().subtract(l.orderedPrice()).abs().compareTo(allowed) > 0) {
                problems.add("%s: unit price %s differs from ordered price %s"
                        .formatted(l.sku(), l.invoicedPrice().toPlainString(), l.orderedPrice().toPlainString()));
            }
            if (l.invoicedTaxRate().compareTo(l.orderedTaxRate()) != 0) {
                problems.add("%s: tax rate %s%% differs from ordered rate %s%%"
                        .formatted(l.sku(), l.invoicedTaxRate().toPlainString(), l.orderedTaxRate().toPlainString()));
            }
        }
        return problems;
    }
}
