package com.procureflow.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class FinancialRulesTest {
    private static BigDecimal d(String v) { return new BigDecimal(v); }

    private static ThreeWayMatcher.Input line(String accepted, String prior, String qty, String price, String tax) {
        return new ThreeWayMatcher.Input("SKU", d("100"), d("10"), d(accepted), d(prior), d(qty), d(price), d(tax));
    }

    @Test void totalsRoundPerLine() {
        var t = Money.totals(List.of(new Money.Line(d("3"), d("0.335"), d("10")), new Money.Line(d("1"), d("10"), d("0"))));
        assertEquals(d("11.01"), t.subtotal());
        assertEquals(d("0.10"), t.tax());
        assertEquals(d("11.11"), t.total());
    }

    @Test void cleanInvoiceMatches() {
        assertTrue(ThreeWayMatcher.match(List.of(line("6", "0", "6", "101", "10"))).isEmpty());
    }

    @Test void quantityPriceAndTaxDiscrepanciesAreFlagged() {
        assertEquals(1, ThreeWayMatcher.match(List.of(line("6", "0", "8", "100", "10"))).size());
        assertEquals(1, ThreeWayMatcher.match(List.of(line("6", "4", "3", "100", "10"))).size());
        assertEquals(1, ThreeWayMatcher.match(List.of(line("6", "0", "6", "101.01", "10"))).size());
        assertEquals(1, ThreeWayMatcher.match(List.of(line("6", "0", "6", "100", "15"))).size());
    }

    @Test void receiptRules() {
        assertEquals(d("10"), ReceiptRules.applyReceipt(d("10"), d("6"), d("4"), d("0"), d("0"), null));
        assertThrows(IllegalArgumentException.class,
                () -> ReceiptRules.applyReceipt(d("10"), d("6"), d("5"), d("0"), d("0"), null));
        assertThrows(IllegalArgumentException.class,
                () -> ReceiptRules.applyReceipt(d("10"), d("0"), d("1"), d("1"), d("0"), " "));
        assertThrows(IllegalArgumentException.class,
                () -> ReceiptRules.applyReceipt(d("10"), d("0"), d("0"), d("0"), d("0"), null));
    }
}
